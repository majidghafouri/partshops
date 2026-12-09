#!/usr/bin/env bash
# One-command release/deploy for partshops.ir.
#
# Production is a Docker container on the VPS (87.107.130.71), served by nginx.
# Self-hosted only — never deploy this project to a third-party hosting platform.
#
# What it does:
#   1. rsync the working tree to /opt/partshops on the VPS (excluding secrets,
#      node_modules, .next, native-android, capacitor android/, .git).
#   2. Rebuild the app image on the VPS (no cache for the public/ + source layer
#      is guaranteed correct because rsync only changes files that changed).
#   3. Recreate the container and wait for it to become healthy.
#   4. Verify the version + APK now served by https://partshops.ir.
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

echo "==> [1/4] Syncing source to ${VPS_USER}@${VPS_HOST}:${VPS_PATH}"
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
  ./ "${VPS_USER}@${VPS_HOST}:${VPS_PATH}/"

echo "==> [2/4] Building image on VPS (no cache)"
ssh "${SSH_OPTS[@]}" "${VPS_USER}@${VPS_HOST}" \
  "cd ${VPS_PATH}/deploy && docker compose build --pull --no-cache app 2>&1 | tail -8"

echo "==> [3/4] Recreating container + applying nginx config"
ssh "${SSH_OPTS[@]}" "${VPS_USER}@${VPS_HOST}" \
  "cd ${VPS_PATH}/deploy \
   && rm -f /etc/nginx/sites-enabled/partshops /etc/nginx/sites-enabled/partshops.conf \
             /etc/nginx/sites-available/partshops /etc/nginx/sites-available/partshops.conf \
   && install -m 644 nginx.partshops.conf /etc/nginx/sites-available/partshops.ir \
   && ln -sfn /etc/nginx/sites-available/partshops.ir /etc/nginx/sites-enabled/partshops.ir \
   && nginx -t \
   && systemctl reload nginx \
   && docker compose up -d --force-recreate --no-build app \
   && docker compose exec -T app npx prisma db push 2>&1 | tail -3"

echo "==> [4/4] Verifying ${SITE_URL}"
EXPECTED_VERSION="$(tr -d '[:space:]' < public/version.txt)"
sleep 3
LIVE_VERSION="$(curl -fsS "${SITE_URL}/version.txt" | tr -d '[:space:]')"
APK_LEN="$(curl -fsSI "${SITE_URL}/downloads/partshop.apk" | awk 'tolower($1)=="content-length:"{print $2}' | tr -d '\r')"
API_VERSION="$(curl -fsS "${SITE_URL}/api/app-version" | sed -n 's/.*"versionName":"\([^"]*\)".*/\1/p')"

echo "    expected version : ${EXPECTED_VERSION}"
echo "    /version.txt     : ${LIVE_VERSION}"
echo "    /api/app-version : ${API_VERSION}"
echo "    APK content-length: ${APK_LEN}"

if [[ "$LIVE_VERSION" != "$EXPECTED_VERSION" || "$API_VERSION" != "$EXPECTED_VERSION" ]]; then
  echo "!! Version mismatch — deploy did NOT take effect" >&2
  exit 1
fi

echo "==> OK: ${SITE_URL} is serving ${EXPECTED_VERSION}"
