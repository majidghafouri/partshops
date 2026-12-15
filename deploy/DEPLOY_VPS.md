# Partshops deploy (self-hosted VPS only)

Production: **`https://partshops.ir`** → nginx → Docker container `partshops-app:latest`,
on VPS **`87.107.130.71`** at `/opt/partshops`. `figureforge.ir` runs on
`127.0.0.1:3000` behind the same nginx and **must not be touched**. Partshops binds
only `127.0.0.1:3001`.

> **Self-hosted only.** Never deploy this project to a third-party hosting
> platform or any `*.app` preview domain. Uploads use local disk
> (`/opt/partshops-data/uploads`).

## Normal release (one command)

From the repo root on your machine:

```bash
./deploy/release.sh
```

It runs five steps and stops on the first failure:
1. `rsync` the working tree to `87.107.130.71:/opt/partshops` (excludes
   `node_modules`, `.next`, `.git`, `native-android`, capacitor `android/`, `.env*`,
   `deploy/.env*`, `deploy/.backup.env`).
2. Rebuild the app image on the VPS (`docker compose build --pull --no-cache app`).
3. Apply Prisma migrations (`deploy/migrate.sh`): baseline a legacy `db push`
   database as `0_init` once, then `prisma migrate deploy` for everything pending.
4. Recreate the app container, wait for its Docker healthcheck, reinstall the nginx
   site config and reload nginx.
5. Run `deploy/smoke-test.sh` against the live site and fail if anything is off.

Overrides: `VPS_HOST`, `VPS_USER`, `VPS_PATH`, `SSH_KEY`, `SITE_URL`.

## Why releases used to "not update"

The website is served by the VPS Docker image. Committing to git does **nothing**
to `partshops.ir`. The new APK only appears after the source is `rsync`-ed to the
VPS **and** the image is rebuilt (`docker compose build`). The APK/`version.txt`
live in `public/`, which is baked into the image at build time.

## Local checks before releasing

```bash
npx prisma generate
npx tsc --noEmit
npm run lint
npm test          # node --test via tsx (tests/*.test.ts)
npm run build
```

## Push a new Android release (APK)

```bash
cd native-android
# bump versionCode/versionName in app/build.gradle.kts
./gradlew :app:assembleRelease
cd ..
cp native-android/app/build/outputs/apk/release/app-release.apk public/downloads/partshop.apk
printf '<NEW VERSION>' > public/version.txt   # must match versionName
git add public/downloads/partshop.apk public/version.txt native-android/app/build.gradle.kts
git commit -m "release: Android <NEW VERSION>"
git push
./deploy/release.sh                            # <-- this is what actually ships it
```

## Push notifications (FCM)

Native push delivery uses Firebase Admin on the server. The Android app registers
its FCM token at `POST /api/notifications/fcm-token` and the server sends pushes
from `src/lib/notifications.ts`. In-app notifications and SSE work without FCM,
but pushes are silent until these variables are set in `deploy/.env`:

```bash
FIREBASE_PROJECT_ID=partshop-xxxxx
FIREBASE_CLIENT_EMAIL=firebase-adminsdk-xxxx@partshop-xxxxx.iam.gserviceaccount.com
FIREBASE_PRIVATE_KEY="-----BEGIN PRIVATE KEY-----\n...\n-----END PRIVATE KEY-----\n"
```

Get them from Firebase Console → Project settings → Service accounts → Generate
new private key. Keep `FIREBASE_PRIVATE_KEY` on one line with literal `\n`
characters between lines. After changing `deploy/.env`, recreate the app
container (`cd /opt/partshops/deploy && docker compose up -d --force-recreate --wait app`).
Invalid/stale device tokens are cleared automatically on the next send.

Expiry notifications depend on `/api/cron/expire` being called. Reads also
expire stale requests opportunistically, but for timely expiry pushes add a
host crontab entry on the VPS:

```bash
*/5 * * * * curl -fsS -H "Authorization: Bearer $CRON_SECRET" https://partshops.ir/api/cron/expire >/dev/null
```

## Health & monitoring

- `GET /api/health` → `200` with `{"ok":true,"db":"up",...}`, `503` if Prisma
  cannot reach Postgres. The Docker healthcheck and the smoke test both use it.
- `deploy/smoke-test.sh` checks the homepage, auth pages, service worker,
  `/api/categories`, auth boundaries (`/api/auth/me` 401, `/api/requests` 403,
  `/api/cron/expire` 401 without a token), health, `version.txt`,
  `/api/app-version`, and that the APK is > 1 MB.
- `gatus` on the backup VPS (`127.0.0.1:8090`, published on `8443`) probes the site,
  `/api/health`, and SSH. Add an alerting target there (Telegram/etc.) when ready.

## Off-site backups

Production backs up daily to a **separate** VPS (`31.56.27.149`) using restic in
front of a private, append-only rest-server. Because the prod → backup route
stalls on large uploads over 8443/9999, `deploy/backup.sh` opens a short-lived SSH
tunnel (port 22) and points restic at `127.0.0.1:18000` → backup `127.0.0.1:8000`.

- Schedule (prod root crontab): `30 3 * * * /opt/partshops/deploy/backup.sh`.
- Prune/check (backup VPS crontab): weekly `deploy/backup-server/prune.sh`.
- Logs rotate via `/etc/logrotate.d/partshops-backup` (prod) and
  `/etc/logrotate.d/backup-prune` (backup VPS).
- A snapshot contains the custom-format DB dump under
  `/var/backups/partshops/partshops-YYYYmmdd-HHMMSS.dump`, uploads under
  `/opt/partshops-data/uploads`, and the deployment secrets/configs
  (`deploy/.env`, `deploy/.env.db`, `nginx.partshops.conf`, `docker-compose.yml`).

### Restore drill

Run on **production** (it needs the DB container and the backup SSH key). Never
restore into a live site without confirming the snapshot first.

```bash
cd /opt/partshops/deploy
set -a; . ./.backup.env; set +a

ssh -i "$BACKUP_SSH_KEY" -o ExitOnForwardFailure=yes \
  -N -L 127.0.0.1:18000:127.0.0.1:8000 "$BACKUP_SSH_HOST" &
TUNNEL_PID=$!

# restic runs in Docker so its version matches the repo
R() { docker run --rm --network host --env-file .backup.env \
  -v /var/cache/restic:/root/.cache/restic restic/restic:latest "$@"; }

R snapshots
R restore latest --target /tmp/restore

# Inspect before touching live data:
ls /tmp/restore/var/backups/partshops/
ls /tmp/restore/opt/partshops-data/uploads/

# Database (destructive: --clean drops existing objects)
docker compose exec -T db pg_restore -U "$POSTGRES_USER" -d "$POSTGRES_DB" \
  --clean --if-exists < /tmp/restore/var/backups/partshops/<dump-file>

# Uploads + secrets/configs
rsync -a --delete /tmp/restore/opt/partshops-data/uploads/ /opt/partshops-data/uploads/
install -m 600 /tmp/restore/opt/partshops/deploy/.env    /opt/partshops/deploy/.env
install -m 600 /tmp/restore/opt/partshops/deploy/.env.db /opt/partshops/deploy/.env.db

kill "$TUNNEL_PID"
cd /opt/partshops/deploy && docker compose up -d --force-recreate --wait app
./smoke-test.sh
```

If the backup VPS disk fills up, run `deploy/backup-server/prune.sh` there and/or
raise the volume size; the repo currently uses ~80 MB per snapshot set.

## Cron secret rotation

`/api/cron/expire` requires `Authorization: Bearer $CRON_SECRET` when
`CRON_SECRET` is set. To rotate (no downtime):

```bash
cd /opt/partshops/deploy
OLD=$(grep -oP '^CRON_SECRET=\K.*' .env)
NEW=$(openssl rand -hex 24)
python3 - "$NEW" <<'PY'
import sys, pathlib, re
p = pathlib.Path('.env'); s = p.read_text()
p.write_text(re.sub(r'^CRON_SECRET=.*$', 'CRON_SECRET=' + sys.argv[1], s, flags=re.M))
PY
crontab -l | sed "s/$OLD/$NEW/" | crontab -
docker compose up -d --force-recreate --wait app

curl -s -o /dev/null -w '%{http_code}\n' -H "Authorization: Bearer $OLD" http://127.0.0.1:3001/api/cron/expire  # 401
curl -s -o /dev/null -w '%{http_code}\n' -H "Authorization: Bearer $NEW" http://127.0.0.1:3001/api/cron/expire  # 200
curl -s -o /dev/null -w '%{http_code}\n' http://127.0.0.1:3001/api/cron/expire                                    # 401
```

## Security features in the app

- **Rate limiting** (`src/lib/rate-limit.ts`): in-memory fixed window, keyed by IP
  and identity, applied to login, register, password change, and OTP request/verify.
  It is process-local and resets on restart — fine for the single app container.
- **Cache headers** (`src/proxy.ts`): `no-store` on `/api/*`, account, admin, seller,
  notification, and request pages; SSE is excluded. Adds `nosniff` and a
  `referrer-policy`. Next 16 uses `proxy.ts` instead of `middleware.ts`.
- **SSE resilience** (`/api/realtime/stream`): heartbeats every 20 s, a 25-minute
  max stream lifetime, and at most 8 concurrent streams per user (oldest evicted).
  The client (`LiveRefresh.tsx`) has a 60 s watchdog and exponential backoff with
  jitter, and keeps its polling fallback.
- **Admin audit log** (`src/lib/audit.ts`, `AuditLog` table): records admin login,
  seller approve/reject/suspend/reactivate, category create/update/delete, and
  admin database-table views. Visible at `/admin/audit` (last 200 rows). Audit
  writes never break the operation they record. Rows are not auto-pruned yet.

## First-time / disaster recovery

```bash
ssh -i ~/.ssh/figureforge_ci root@87.107.130.71
mkdir -p /opt/partshops-data/postgres /opt/partshops-data/uploads
cd /opt/partshops
cp deploy/.env.example deploy/.env          # then edit real secrets
cp deploy/.env.db.example deploy/.env.db    # then edit DB password
cd deploy && docker compose up -d --build && ./migrate.sh
```

If the DB is empty, `migrate.sh` applies `0_init` and the rest from scratch.

Nginx (already configured):

```bash
cp /opt/partshops/deploy/nginx.partshops.conf /etc/nginx/sites-available/partshops
ln -s /etc/nginx/sites-available/partshops /etc/nginx/sites-enabled/partshops
nginx -t && systemctl reload nginx
certbot --nginx -d partshops.ir -d www.partshops.ir
```

## Notes

- Uploads: local disk (`UPLOAD_DIR=/app/data/uploads`), persisted via the
  `/opt/partshops-data/uploads` bind mount.
- Google OAuth redirect URI: `https://partshops.ir/api/auth/google/callback`.
- Do **not** modify `/opt/figureforge` or its nginx config.
