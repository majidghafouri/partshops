#!/usr/bin/env bash
# Off-site backup of the production VPS.
#
# Runs from root's cron on the production host. Dumps Postgres, then snapshots
# uploads + deployment secrets/config to the restic repo on the backup VPS.
#
# The production -> backup VPS path only carries large uploads over SSH port 22
# (the alternate 8443/9999 ports stall on that route), so the restic client
# talks to the rest-server through a short-lived SSH tunnel on localhost. The
# restic client runs in the official Docker image so its version always matches
# the repo (created by a current restic on the backup server).
#
# One-time setup on production:
#   install deploy/.backup.env (root, 0600) and the backup SSH key
#   restic init is done once from the backup server itself (see DEPLOY_VPS.md)
set -euo pipefail

DEPLOY_DIR="$(cd "$(dirname "$0")" && pwd)"
BACKUP_ENV="${BACKUP_ENV:-$DEPLOY_DIR/.backup.env}"
STAGING_DIR="${STAGING_DIR:-/var/backups/partshops}"
DB_CONTAINER="${DB_CONTAINER:-partshops-db-1}"
DATA_DIR="${DATA_DIR:-/opt/partshops-data}"
RESTIC_IMAGE="${RESTIC_IMAGE:-restic/restic:latest}"
CACHE_DIR="${CACHE_DIR:-/var/cache/restic}"

[[ -r "$BACKUP_ENV" ]] || { echo "missing $BACKUP_ENV" >&2; exit 1; }

set -a
# shellcheck disable=SC1090
. "$BACKUP_ENV"
set +a

: "${RESTIC_REPOSITORY:?}"
: "${RESTIC_PASSWORD:?}"
: "${BACKUP_SSH_KEY:?}"
: "${BACKUP_SSH_HOST:?}"
BACKUP_TUNNEL_PORT="${BACKUP_TUNNEL_PORT:-18000}"

# Never let two runs overlap (a slow backup + the next cron tick).
exec 9>/var/lock/partshops-backup.lock
flock -n 9 || { echo "another backup is already running"; exit 0; }

mkdir -p "$STAGING_DIR" "$CACHE_DIR"
chmod 700 "$STAGING_DIR"

# --- SSH tunnel to the backup VPS rest-server --------------------------------
SSH_PID=""
cleanup() {
  if [[ -n "$SSH_PID" ]]; then
    kill "$SSH_PID" 2>/dev/null || true
    wait "$SSH_PID" 2>/dev/null || true
  fi
}
trap cleanup EXIT INT TERM

if ss -ltn "sport = :$BACKUP_TUNNEL_PORT" 2>/dev/null | grep -q LISTEN; then
  echo "port $BACKUP_TUNNEL_PORT already in use; refusing to guess a listener" >&2
  exit 1
fi

ssh -i "$BACKUP_SSH_KEY" \
  -o BatchMode=yes -o StrictHostKeyChecking=yes -o ExitOnForwardFailure=yes \
  -o ServerAliveInterval=30 -o ConnectTimeout=15 \
  -N -L "127.0.0.1:${BACKUP_TUNNEL_PORT}:127.0.0.1:8000" \
  "$BACKUP_SSH_HOST" </dev/null &
SSH_PID=$!

for _ in $(seq 1 20); do
  ss -ltn "sport = :$BACKUP_TUNNEL_PORT" 2>/dev/null | grep -q LISTEN && break
  kill -0 "$SSH_PID" 2>/dev/null || { echo "backup tunnel died" >&2; exit 1; }
  sleep 1
done
ss -ltn "sport = :$BACKUP_TUNNEL_PORT" 2>/dev/null | grep -q LISTEN \
  || { echo "backup tunnel did not come up" >&2; exit 1; }

DB_USER="$(sed -n 's/^POSTGRES_USER=//p' "$DEPLOY_DIR/.env.db" | tail -1)"
DB_NAME="$(sed -n 's/^POSTGRES_DB=//p' "$DEPLOY_DIR/.env.db" | tail -1)"
DB_PASS="$(sed -n 's/^POSTGRES_PASSWORD=//p' "$DEPLOY_DIR/.env.db" | tail -1)"
DB_NAME="${DB_NAME:-partshops}"
: "${DB_USER:?could not read POSTGRES_USER from .env.db}"

DUMP_FILE="$STAGING_DIR/partshops-$(date +%Y%m%d-%H%M%S).dump"
docker exec -e PGPASSWORD="$DB_PASS" "$DB_CONTAINER" \
  pg_dump -U "$DB_USER" -d "$DB_NAME" --format=custom --no-owner --no-acl > "$DUMP_FILE"
chmod 600 "$DUMP_FILE"

# restic keeps the history; only retain the two newest local dumps.
ls -1t "$STAGING_DIR"/partshops-*.dump 2>/dev/null | tail -n +3 | xargs -r rm -f

restic_run() {
  docker run --rm --network host \
    --env-file "$BACKUP_ENV" \
    -v "$DEPLOY_DIR:$DEPLOY_DIR:ro" \
    -v "$DATA_DIR:$DATA_DIR:ro" \
    -v "$STAGING_DIR:$STAGING_DIR:ro" \
    -v "$CACHE_DIR:/root/.cache/restic" \
    "$RESTIC_IMAGE" "$@"
}

restic_run backup \
  --host partshops-prod \
  --tag partshops \
  "$DUMP_FILE" \
  "$DATA_DIR/uploads" \
  "$DEPLOY_DIR/.env" \
  "$DEPLOY_DIR/.env.db" \
  "$DEPLOY_DIR/nginx.partshops.conf" \
  "$DEPLOY_DIR/docker-compose.yml"

# Cheap integrity check every run; prune.sh does a full check weekly.
restic_run check --read-data-subset=1/20
