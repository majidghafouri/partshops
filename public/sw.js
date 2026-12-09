const CACHE = "partshop-static-v2";
const STATIC_PREFIXES = ["/_next/static/"];

self.addEventListener("install", () => {
  self.skipWaiting();
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    (async () => {
      const keys = await caches.keys();
      await Promise.all(keys.filter((key) => key !== CACHE).map((key) => caches.delete(key)));
      await self.clients.claim();
    })()
  );
});

self.addEventListener("fetch", (event) => {
  const request = event.request;
  if (request.method !== "GET") return;

  const url = new URL(request.url);
  if (url.origin !== self.location.origin) return;

  // Never intercept navigations, Next.js RSC payloads, API calls, or live event
  // streams. Caching those breaks client-side routing and realtime updates, and
  // would also risk serving one user's cached response to another.
  if (request.mode === "navigate") return;
  if (url.searchParams.has("_rsc")) return;
  if (url.pathname.startsWith("/api/")) return;
  if (request.headers.get("accept")?.includes("text/event-stream")) return;

  // Only cache immutable, content-hashed build assets.
  if (!STATIC_PREFIXES.some((prefix) => url.pathname.startsWith(prefix))) return;

  event.respondWith(
    caches.open(CACHE).then(async (cache) => {
      const cached = await cache.match(request);
      if (cached) return cached;
      const response = await fetch(request);
      if (response && response.status === 200) {
        await cache.put(request, response.clone()).catch(() => {});
      }
      return response;
    })
  );
});
