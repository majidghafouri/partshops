#!/usr/bin/env bash
# Apply Prisma migrations on the production host.
#
# Databases created before migrations were introduced (with `prisma db push`)
# have the schema but no `_prisma_migrations` history. On the first run this
# stamps the initial migration as already applied (no SQL re-run), then applies
# anything pending. Safe to run on every deploy; it is idempotent.
set -euo pipefail

DEPLOY_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$DEPLOY_DIR"

set -a
# shellcheck disable=SC1091
. ./.env.db
set +a

: "${POSTGRES_USER:?}"
: "${POSTGRES_DB:?}"
BASELINE="${BASELINE_MIGRATION:-0_init}"

echo "==> ensuring database is up"
docker compose up -d --wait db

psql_query() {
  docker compose exec -T db psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -tAc "$1"
}

has_legacy_schema="$(psql_query "SELECT to_regclass('public.\"User\"') IS NOT NULL")"
has_legacy_schema="${has_legacy_schema//[[:space:]]/}"

has_migrations_table="$(psql_query "SELECT to_regclass('public._prisma_migrations') IS NOT NULL")"
has_migrations_table="${has_migrations_table//[[:space:]]/}"

baseline_applied="f"
if [[ "$has_migrations_table" == "t" ]]; then
  baseline_applied="$(psql_query "SELECT EXISTS (SELECT 1 FROM _prisma_migrations WHERE migration_name = '$BASELINE')")"
  baseline_applied="${baseline_applied//[[:space:]]/}"
fi

if [[ "$has_legacy_schema" == "t" && "$baseline_applied" != "t" ]]; then
  echo "==> existing schema without migration history; baselining as $BASELINE"
  docker compose run --rm --no-deps app npx prisma migrate resolve --applied "$BASELINE"
fi

echo "==> applying pending migrations"
docker compose run --rm --no-deps app npx prisma migrate deploy
