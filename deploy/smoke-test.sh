#!/usr/bin/env bash
# Post-deploy smoke test for partshops.ir.
#
# Verifies the public site, the DB-backed health endpoint, auth boundaries,
# version/APK assets, and (when EXPECTED_VERSION is set) that the release that
# was just deployed is actually the one being served.
#
# Usage: ./deploy/smoke-test.sh
#   SITE_URL          default https://partshops.ir
#   EXPECTED_VERSION  optional; compared against /version.txt and /api/app-version
set -uo pipefail

SITE_URL="${SITE_URL:-https://partshops.ir}"
EXPECTED_VERSION="${EXPECTED_VERSION:-}"
FAIL=0

pass() { printf '  ok   %s\n' "$1"; }
fail() { printf '  FAIL %s\n' "$1"; FAIL=1; }

http_code() {
  curl -sS -o /dev/null -w '%{http_code}' --max-time 20 "$1" 2>/dev/null || echo 000
}

check_code() {
  local name="$1" url="$2" want="$3" code
  code="$(http_code "$url")"
  if [[ "$code" == "$want" ]]; then
    pass "$name -> $code"
  else
    fail "$name -> got $code, want $want ($url)"
  fi
}

echo "==> smoke test ${SITE_URL}"
check_code "homepage" "${SITE_URL}/" 200
check_code "login page" "${SITE_URL}/auth/login" 200
check_code "register page" "${SITE_URL}/auth/register" 200
check_code "service worker" "${SITE_URL}/sw.js" 200
check_code "categories api" "${SITE_URL}/api/categories?flat=1" 200
check_code "auth/me (anonymous)" "${SITE_URL}/api/auth/me" 401
check_code "requests (anonymous)" "${SITE_URL}/api/requests" 403
check_code "cron without token" "${SITE_URL}/api/cron/expire" 401

health="$(curl -sS --max-time 20 "${SITE_URL}/api/health" 2>/dev/null || true)"
if [[ "$health" == *'"ok":true'* && "$health" == *'"db":"up"'* ]]; then
  pass "health ok + db up"
else
  fail "health -> ${health:-<empty>}"
fi

if [[ -n "$EXPECTED_VERSION" ]]; then
  live_version="$(curl -sS --max-time 20 "${SITE_URL}/version.txt" 2>/dev/null | tr -d '[:space:]')"
  api_version="$(curl -sS --max-time 20 "${SITE_URL}/api/app-version" 2>/dev/null | sed -n 's/.*"versionName":"\([^"]*\)".*/\1/p')"

  if [[ "$live_version" == "$EXPECTED_VERSION" ]]; then
    pass "version.txt -> $live_version"
  else
    fail "version.txt -> got '${live_version}', want '$EXPECTED_VERSION'"
  fi

  if [[ "$api_version" == "$EXPECTED_VERSION" ]]; then
    pass "app-version -> $api_version"
  else
    fail "app-version -> got '${api_version}', want '$EXPECTED_VERSION'"
  fi
fi

apk_len="$(curl -sSI --max-time 20 "${SITE_URL}/downloads/partshop.apk" 2>/dev/null | awk 'tolower($1)=="content-length:"{print $2}' | tr -d '\r')"
if [[ -n "$apk_len" && "$apk_len" -gt 1000000 ]]; then
  pass "apk content-length -> $apk_len"
else
  fail "apk content-length -> '${apk_len:-<empty>}'"
fi

if [[ "$FAIL" -ne 0 ]]; then
  echo "==> SMOKE TEST FAILED"
  exit 1
fi
echo "==> smoke test passed"
