<!-- BEGIN:nextjs-agent-rules -->

# This is NOT the Next.js you know

This version has breaking changes — APIs, conventions, and file structure may all differ from your training data. Read the relevant guide in `node_modules/next/dist/docs/` (resolved from this file's directory; in monorepos the `next` package may not be visible from the repo root) before writing any code. Heed deprecation notices.

This block is written and re-added by `next dev` — verify at `node_modules/next/dist/server/lib/generate-agent-files.js`. Removing it from a diff only re-creates the uncommitted change; committing it with your work keeps the tree clean.

<!-- END:nextjs-agent-rules -->

# Deployment (READ THIS FIRST)

Production is **`https://partshops.ir`**, served by a **Docker container on the VPS
`87.107.130.71`** (`/opt/partshops`, nginx → `127.0.0.1:3001`).

- **Self-hosted only.** Never deploy this project to a third-party hosting platform
  or any `*.app` preview domain. The only deploy target is the VPS below.
- Uploads use **local disk** (`/app/data/uploads`).
- Committing/pushing to git does **not** deploy. Deploy with:

  ```bash
  ./deploy/release.sh
  ```

  This rsyncs source to the VPS, rebuilds the Docker image, recreates the
  container, and verifies the live version == `public/version.txt`.
- The APK (`public/downloads/partshop.apk`) and `public/version.txt` are baked
  into the image at build time, so **you must rebuild the image** (the script
  does) — copying files into a running container does not update them.
- Full details and the Android release steps: `deploy/DEPLOY_VPS.md`.

