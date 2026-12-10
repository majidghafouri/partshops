#!/usr/bin/env bash
# One-command release/deploy for partshops.ir.
#
# Production is a Docker container on the VPS (87.107.130.71), served by nginx.
# Self-hosted only — never deploy this project to a third-party hosting platform.
#
# What it does:
#   1. rsync the working tree to /opt/partshops on the VPS (excluding secrets,
#      node_modules, .next, native-android, capacitor android/, .git).
#   2. Rebuild the app image on the VPS (no cache, so public/ + source is fresh).
#   3. Apply Prisma migrations (baseline the legacy db-push schema once, then
#      `prisma migrate deploy`).
#   4. Recreate the container (wait for its healthcheck) and reload nginx.
#   5. Run the post-deploy smoke test against the live site.
#
# Usage (from repo root):
#   ./deploy/release.sh
#
# Override target with env vars if needed:
#   VPS_HOST, VPS_USER, VPS_PATH, SSH_KEY, SITE_URL

set -euo pipefail

VPS_HOST="${VPS_HOST:-87.107.130.71}"
VPS_USER="${VPS_USER:-root}"
VPS_PATH="${VPS_PATH:-/opt/partshops}"
SSH_KEY="${SSH_KEY:-$HOME/.ssh/figureforge_ci}"
SITE_URL="${SITE_URL:-https://partshops.ir}"

SSH_OPTS=(-o StrictHostKeyChecking=no -o ConnectTimeout=15 -o ServerAliveInterval=30 -o ServerAliveCountMax=20)
if [[ -f "$SSH_KEY" ]]; then
  SSH_OPTS+=(-i "$SSH_KEY")
fi

REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$REPO_ROOT"

chmod +x deploy/migrate.sh deploy/smoke-test.sh deploy/backup.sh 2>/dev/null || true

echo "==> [1/5] Syncing source to ${VPS_USER}@${VPS_HOST}:${VPS_PATH}"
rsync -az --delete \
  -e "ssh ${SSH_OPTS[*]}" \
  --exclude node_modules \
  --exclude .next \
  --exclude .git \
  --exclude native-android \
  --exclude android \
  --exclude ios \
  --include '.env.example' \
  --include '.env.db.example' \
  --exclude '.env' \
  --exclude '.env.*' \
  --exclude 'deploy/.env' \
  --exclude 'deploy/.env.db' \
  --exclude 'deploy/.backup.env' \
  ./ "${VPS_USER}@${VPS_HOST}:${VPS_PATH}/"

echo "==> [2/5] Building image on VPS (no cache)"
ssh "${SSH_OPTS[@]}" "${VPS_USER}@${VPS_HOST}" \
  "cd ${VPS_PATH}/deploy && docker compose build --pull --no-cache app 2>&1 | tail -8"

echo "==> [3/5] Applying database migrations"
ssh "${SSH_OPTS[@]}" "${VPS_USER}@${VPS_HOST}" \
  "cd ${VPS_PATH}/deploy && ./migrate.sh"

echo "==> [4/5] Recreating container + applying nginx config"
ssh "${SSH_OPTS[@]}" "${VPS_USER}@${VPS_HOST}" \
  "cd ${VPS_PATH}/deploy \
   && rm -f /etc/nginx/sites-enabled/partshops /etc/nginx/sites-enabled/partshops.conf \
             /etc/nginx/sites-available/partshops /etc/nginx/sites-available/partshops.conf \
   && install -m 644 nginx.partshops.conf /etc/nginx/sites-available/partshops.ir \
   && ln -sfn /etc/nginx/sites-available/partshops.ir /etc/nginx/sites-enabled/partshops.ir \
   && nginx -t \
   && systemctl reload nginx \
   && docker compose up -d --force-recreate --no-build --wait app"

echo "==> [5/5] Smoke test ${SITE_URL}"
EXPECTED_VERSION="$(tr -d '[:space:]' < public/version.txt)" \
  SITE_URL="${SITE_URL}" \
  ./deploy/smoke-test.sh

echo "==> OK: ${SITE_URL} is serving $(cat public/version.txt)"
