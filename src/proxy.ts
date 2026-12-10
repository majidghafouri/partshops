import { NextResponse } from "next/server";
import type { NextRequest } from "next/server";

// Next.js 16 renamed `middleware` to `proxy`. This runs before route handlers
// and pages, and stamps private/no-store caching on every authenticated or
// user-specific response so browsers and intermediaries never store it.
const NO_STORE = "private, no-store, no-cache, must-revalidate, max-age=0";

export function proxy(request: NextRequest) {
  const response = NextResponse.next();
  const { pathname } = request.nextUrl;

  response.headers.set("X-Content-Type-Options", "nosniff");
  response.headers.set("Referrer-Policy", "strict-origin-when-cross-origin");

  // The SSE endpoint sets its own long-lived streaming cache headers.
  if (pathname !== "/api/realtime/stream") {
    response.headers.set("Cache-Control", NO_STORE);
    response.headers.set("Pragma", "no-cache");
  }

  return response;
}

export const config = {
  matcher: [
    "/api/:path*",
    "/account/:path*",
    "/admin/:path*",
    "/seller/:path*",
    "/notifications/:path*",
    "/request/:path*",
  ],
};
