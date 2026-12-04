#!/usr/bin/env bash
set -euo pipefail

# Run on VPS from /opt/partshops/deploy
# Usage: ./deploy.sh

cd "$(dirname "$0")"

echo "==> Building and starting partshops (isolated from figureforge)..."
docker compose up -d --build

echo "==> Waiting for DB..."
docker compose exec -T db sh -lc 'until pg_isready -U "$POSTGRES_USER" -d partshops; do sleep 1; done'

echo "==> Applying Prisma schema..."
docker compose exec -T app npx prisma db push

echo "==> Status"
docker compose ps

echo "==> Health check (local)"
curl -fsS http://127.0.0.1:3001/ >/dev/null && echo "OK: app responding on 127.0.0.1:3001"
