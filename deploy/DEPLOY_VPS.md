# Partshops VPS deploy (alongside figureforge.ir)

Target VPS: `87.107.130.71` (Ubuntu, Docker + nginx already running).  
`figureforge.ir` runs on `127.0.0.1:3000` behind nginx and **must not be touched**.

## 1) Copy project to server (safe: new folder)
On your machine:
```bash
rsync -az --delete \
  --exclude node_modules --exclude .next --exclude .git \
  --exclude native-android --exclude .env --exclude .env.* \
  ./ root@87.107.130.71:/opt/partshops/
```

## 2) Create env files on server
```bash
ssh root@87.107.130.71
mkdir -p /opt/partshops-data/postgres
cd /opt/partshops
cp deploy/.env.example .env
cp deploy/.env.db.example .env.db
# edit .env and .env.db with real secrets/passwords
```

Important `.env` values:
- `DATABASE_URL=postgresql://partshops:<db-pass>@db:5432/partshops?schema=public`
- `AUTH_SECRET` / `CRON_SECRET`: long random strings
- `NEXT_PUBLIC_APP_URL=https://partshops.ir`
- `RESEND_API_KEY`, `RESEND_FROM=پارت شاپ <no-reply@partshops.ir>`
- `GOOGLE_CLIENT_ID/SECRET` (keep same as prod or create new)
- `BLOB_READ_WRITE_TOKEN` if keeping Vercel Blob uploads

## 3) Build and start (isolated, no impact on figureforge)
```bash
cd /opt/partshops/deploy
docker compose up -d --build
docker compose ps
docker compose logs -f app
```
This binds only `127.0.0.1:3001` (figureforge uses 3000).

## 4) Run DB schema push (first deploy)
```bash
cd /opt/partshops/deploy
docker compose exec app npx prisma db push
```
(Or run from a one-off node container with same env; `app` image includes prisma.)

## 5) Nginx + SSL (only after DNS points to VPS)
Copy config:
```bash
cp /opt/partshops/deploy/nginx.partshops.conf /etc/nginx/sites-available/partshops
ln -s /etc/nginx/sites-available/partshops /etc/nginx/sites-enabled/partshops
nginx -t && systemctl reload nginx
```

Issue cert (after A record for `partshops.ir` and `www.partshops.ir` -> `87.107.130.71`):
```bash
apt-get update && apt-get install -y certbot python3-certbot-nginx
certbot --nginx -d partshops.ir -d www.partshops.ir
```

## 6) Cron (Vercel cron replacement)
On VPS crontab:
```bash
crontab -e
# daily expire job
0 0 * * * curl -fsS -H "Authorization: Bearer $CRON_SECRET" https://partshops.ir/api/cron/expire >/dev/null 2>&1
```
(or call localhost:3001)

## 7) DNS cutover (no side effects now)
- Current: partshops.ir points to Vercel
- Switch A/AAAA to VPS when ready. No active users, so brief downtime is fine.
- Keep Vercel project intact as rollback until VPS is verified.

## Rollback
- Point DNS back to Vercel.
- VPS containers are isolated; stopping them does not affect figureforge:
  `cd /opt/partshops/deploy && docker compose down`

## Notes
- Uploads currently use Vercel Blob (`@vercel/blob`). On VPS this still works if `BLOB_READ_WRITE_TOKEN` is set. To move uploads fully off Vercel, switch to local/S3 storage later.
- Google OAuth: add/keep authorized redirect URI `https://partshops.ir/api/auth/google/callback`.
- Do **not** modify `/opt/figureforge` or its nginx config.
