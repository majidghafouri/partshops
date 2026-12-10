#!/usr/bin/env bash
# Prune an append-only restic repo from the backup server itself.
# Runs on 31.56.27.149; see the weekly root cron entry.
#
# Usage: prune.sh <repo-name>   (repo lives at /opt/backups/restic/<repo-name>)
set -euo pipefail

REPO_ROOT="${REPO_ROOT:-/opt/backups/restic}"
PASS_FILE="${PASS_FILE:-/opt/backup-stack/repo.pass}"
REPO_NAME="${1:-partshops}"

REPO="$REPO_ROOT/$REPO_NAME"
[[ -d "$REPO" ]] || { echo "no repo at $REPO" >&2; exit 1; }
[[ -r "$PASS_FILE" ]] || { echo "missing repo password file $PASS_FILE" >&2; exit 1; }

echo "==> prune $REPO"
restic -r "$REPO" --password-file "$PASS_FILE" forget \
  --keep-daily 7 --keep-weekly 4 --keep-monthly 6 --prune

echo "==> check $REPO"
restic -r "$REPO" --password-file "$PASS_FILE" check
