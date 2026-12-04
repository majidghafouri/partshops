# Partshop — resume TODO

Updated: 2026-12-04. Production build is deployed to `https://partshops.ir`; OTP email flow is live via Resend. Native Android app scaffolded in `native-android/` (debug APK builds).

## Must finish

- [x] Email OTP rollout (Resend primary, SMTP fallback):
  - `RESEND_API_KEY` is wired in `src/lib/email.ts` and works locally; SMTP stays as fallback when `RESEND_API_KEY` is absent.
  - `partshops.ir` is verified in Resend; local `RESEND_FROM` is now `پارت شاپ <no-reply@partshops.ir>` and a test send with that sender succeeded.
  - Add `RESEND_API_KEY` + `RESEND_FROM` to Vercel production env, redeploy, then smoke-test `/api/auth/otp/request` and `/api/auth/otp/verify` with a real inbox.
  - Confirm cooldown/correct-code/wrong-code errors remain Farsi and field-specific (`field: "email"`).
- [x] Push the `OtpCode` schema change (`phone` → `email`) with `npm run db:push` before deploying; existing OTP rows are disposable.
- [ ] Backfill emails for legacy phone-only accounts: login/OTP are email-only now, so any production user without an `email` can no longer sign in.
- [ ] Confirm Google OAuth in Google Cloud Console:
  - Authorized redirect URIs: `https://partshops.ir/api/auth/google/callback` and `http://localhost:3000/api/auth/google/callback`.
  - Click through production Google login/register once.
  - Rotate the Google client secret if it was shared in chat.
- [x] Admin/user password-change flow added (`/api/auth/password`, `/account/settings`); admin should still rotate the seeded credential via the settings page.
- [ ] Refresh local Vercel Blob OIDC token if local upload testing is needed again via `vercel env pull .env.local`.

## Production notes already done

- Additive Prisma schema change for `Attachment` was pushed and deployed.
- Private Vercel Blob uploads were converted to OIDC presigned flow (`handleUploadPresigned` + `uploadPresigned`).
- Verified production image/audio/video upload, request creation, authenticated attachment proxy, and anonymous `401` blocking; smoke user and blobs were cleaned up.
- OTP production fallback correctly returns Farsi `503` with `field: "email"` until SMTP is configured.
- Git repository is live on GitHub (`majidghafouri/partshops`); all source changes are committed/pushed and deployed.
- Seller signup is now minimal with guided profile onboarding; Dana font applied.

## Optional later polish

- [x] Account settings page added (profile + password change).
- [ ] Email verification and password reset (SMTP transport now exists in `src/lib/email.ts`; reuse it for these flows).
- [x] 404/error/loading pages, sitemap, robots, and toast notifications added.
- [ ] Add orphan Blob cleanup if attachment rows are deleted without deleting Blob objects.
