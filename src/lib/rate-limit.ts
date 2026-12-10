// In-memory fixed-window rate limiter.
//
// The app runs as a single Docker container (partshops-app), so a process-local
// map is sufficient; it survives request handling but resets on deploy/restart.
// Use it to blunt brute-force and abuse on unauthenticated endpoints, not as a
// durable quota.

interface Bucket {
  count: number;
  resetAt: number;
}

export interface RateLimitResult {
  allowed: boolean;
  limit: number;
  remaining: number;
  retryAfterSeconds: number;
  resetAt: number;
}

const globalForRateLimit = globalThis as unknown as {
  __partshopRateLimitBuckets?: Map<string, Bucket>;
  __partshopRateLimitSweep?: number;
};

const buckets =
  globalForRateLimit.__partshopRateLimitBuckets ??
  (globalForRateLimit.__partshopRateLimitBuckets = new Map<string, Bucket>());

const SWEEP_INTERVAL_MS = 60_000;

function sweep(now: number) {
  const last = globalForRateLimit.__partshopRateLimitSweep ?? 0;
  if (now - last < SWEEP_INTERVAL_MS) return;
  globalForRateLimit.__partshopRateLimitSweep = now;
  for (const [key, bucket] of buckets) {
    if (bucket.resetAt <= now) buckets.delete(key);
  }
}

export function rateLimit(key: string, limit: number, windowMs: number): RateLimitResult {
  const now = Date.now();
  sweep(now);

  let bucket = buckets.get(key);
  if (!bucket || bucket.resetAt <= now) {
    bucket = { count: 0, resetAt: now + windowMs };
    buckets.set(key, bucket);
  }

  bucket.count += 1;
  const retryAfterSeconds = Math.max(1, Math.ceil((bucket.resetAt - now) / 1000));

  return {
    allowed: bucket.count <= limit,
    limit,
    remaining: Math.max(0, limit - bucket.count),
    retryAfterSeconds,
    resetAt: bucket.resetAt,
  };
}

// Best-effort client IP. nginx in production sets X-Real-IP and X-Forwarded-For;
// the first XFF entry is the original client.
export function clientIp(request: Request): string {
  const forwarded = request.headers.get("x-forwarded-for");
  if (forwarded) {
    const first = forwarded.split(",")[0]?.trim();
    if (first) return first;
  }
  return (
    request.headers.get("x-real-ip")?.trim() ||
    request.headers.get("cf-connecting-ip")?.trim() ||
    "unknown"
  );
}

export const RATE_LIMIT_MESSAGE = "تعداد تلاش‌ها زیاد است. لطفاً چند دقیقه بعد دوباره تلاش کنید.";

export function rateLimitedMessage(result: RateLimitResult) {
  return {
    error: RATE_LIMIT_MESSAGE,
    retryAfterSeconds: result.retryAfterSeconds,
  };
}
