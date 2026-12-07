# Partshops deploy (VPS only — there is NO Vercel)

Production: **`https://partshops.ir`** → nginx → Docker container `partshops-app:latest`,
on VPS **`87.107.130.71`** at `/opt/partshops`. `figureforge.ir` runs on
`127.0.0.1:3000` behind the same nginx and **must not be touched**. Partshops binds
only `127.0.0.1:3001`.

> **Never deploy this project to Vercel.** All previous Vercel config was removed.
> Uploads use local disk (`/app/data/uploads`), not Vercel Blob.

## Normal release (one command)

From the repo root on your machine:

```bash
./deploy/release.sh
```

It does everything:
1. `rsync` the working tree to `87.107.130.71:/opt/partshops` (excludes `.env*`,
   `node_modules`, `.next`, `.git`, `native-android`, capacitor `android/`).
2. Rebuild the app image on the VPS (`docker compose build app`).
3. Recreate the container (`up -d --no-build`) and `prisma db push`.
4. Verify `https://partshops.ir/version.txt`, `/api/app-version`, and the APK, and
   **fail loudly if the live version != `public/version.txt`**.

Overrides: `VPS_HOST`, `VPS_USER`, `VPS_PATH`, `SSH_KEY`, `SITE_URL`.

## Why releases used to "not update"

The website is served by the VPS Docker image. Committing to git or deploying to
Vercel does **nothing** to `partshops.ir`. The new APK only appears after the source
is `rsync`-ed to the VPS **and** the image is rebuilt (`docker compose build`). The
APK/`version.txt` live in `public/`, which is baked into the image at build time — so
you must rebuild, not just copy files into a running container.

## Push a new Android release (APK)

```bash
cd native-android
# bump versionCode/versionName in app/build.gradle.kts
./gradlew :app:assembleRelease
cd ..
cp native-android/app/build/outputs/apk/release/app-release.apk public/downloads/partshop.apk
printf '<NEW VERSION>' > public/version.txt   # must match versionName
git add public/downloads/partshop.apk public/version.txt native-android/app/build.gradle.kts
git commit -m "📦 release: Android <NEW VERSION>"
git push
./deploy/release.sh                            # <-- this is what actually ships it
```

## First-time / disaster recovery

```bash
ssh -i ~/.ssh/figureforge_ci root@87.107.130.71
mkdir -p /opt/partshops-data/postgres /opt/partshops-data/uploads
cd /opt/partshops
cp deploy/.env.example deploy/.env          # then edit real secrets
cp deploy/.env.db.example deploy/.env.db    # then edit DB password
cd deploy && docker compose up -d --build && docker compose exec -T app npx prisma db push
```

Nginx (already configured):
```bash
cp /opt/partshops/deploy/nginx.partshops.conf /etc/nginx/sites-available/partshops
ln -s /etc/nginx/sites-available/partshops /etc/nginx/sites-enabled/partshops
nginx -t && systemctl reload nginx
certbot --nginx -d partshops.ir -d www.partshops.ir
```

Cron (already installed on the VPS): daily expire job
```bash
0 0 * * * curl -fsS -H "Authorization: Bearer $CRON_SECRET" http://127.0.0.1:3001/api/cron/expire >/dev/null 2>&1 # partshops expire
```

## Notes
- Uploads: local disk (`UPLOAD_DIR=/app/data/uploads`), persisted via the
  `/opt/partshops-data/uploads` bind mount. No Vercel Blob.
- Google OAuth redirect URI: `https://partshops.ir/api/auth/google/callback`.
- Do **not** modify `/opt/figureforge` or its nginx config.
