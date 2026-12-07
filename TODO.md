# Partshop — resume TODO

Updated: 2026-12-04. Production build is deployed to `https://partshops.ir`; OTP email flow is live via Resend. Native Android app scaffolded in `native-android/` (debug APK builds).

## Must finish

- [x] Email OTP rollout (Resend primary, SMTP fallback):
  - `RESEND_API_KEY` is wired in `src/lib/email.ts` and works locally; SMTP stays as fallback when `RESEND_API_KEY` is absent.
  - `partshops.ir` is verified in Resend; local `RESEND_FROM` is now `پارت شاپ <no-reply@partshops.ir>` and a test send with that sender succeeded.
  - `RESEND_API_KEY` + `RESEND_FROM` are set in the VPS `deploy/.env`; smoke-test `/api/auth/otp/request` and `/api/auth/otp/verify` with a real inbox after `./deploy/release.sh`.
  - Confirm cooldown/correct-code/wrong-code errors remain Farsi and field-specific (`field: "email"`).
- [x] Push the `OtpCode` schema change (`phone` → `email`) with `npm run db:push` before deploying; existing OTP rows are disposable.
- [x] Backfill emails for legacy phone-only accounts: no production users yet, so no backfill needed.
- [x] Confirm Google OAuth in Google Cloud Console:
  - Authorized redirect URIs: `https://partshops.ir/api/auth/google/callback` and `http://localhost:3000/api/auth/google/callback`.
  - Click through production Google login/register once.
  - Rotate the Google client secret if it was shared in chat.
- [x] Admin/user password-change flow added (`/api/auth/password`, `/account/settings`); admin should still rotate the seeded credential via the settings page.

## Production notes already done

- Additive Prisma schema change for `Attachment` was pushed and deployed.
- Uploads now use local disk storage on the VPS (Vercel Blob removed entirely).
- Verified production image/audio/video upload, request creation, authenticated attachment proxy, and anonymous `401` blocking; smoke user and blobs were cleaned up.
- OTP production fallback correctly returns Farsi `503` with `field: "email"` until SMTP is configured.
- Git repository is live on GitHub (`majidghafouri/partshops`). Deploys go to the VPS via `./deploy/release.sh` (no Vercel).
- Seller signup is now minimal with guided profile onboarding; Dana font applied.

## Optional later polish

- [x] Account settings page added (profile + password change).
- [ ] Email verification and password reset (SMTP transport now exists in `src/lib/email.ts`; reuse it for these flows).
- [x] 404/error/loading pages, sitemap, robots, and toast notifications added.
- [ ] Add orphan Blob cleanup if attachment rows are deleted without deleting Blob objects.
