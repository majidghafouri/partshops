import test from "node:test";
import assert from "node:assert/strict";
import {
  clientIp,
  rateLimit,
  rateLimitedMessage,
  RATE_LIMIT_MESSAGE,
} from "../src/lib/rate-limit";

function uniqueKey(label: string): string {
  return `test-${label}-${Math.random().toString(36).slice(2)}`;
}

test("allows requests up to the limit, then blocks", () => {
  const key = uniqueKey("basic");

  const first = rateLimit(key, 3, 60_000);
  assert.equal(first.allowed, true);
  assert.equal(first.limit, 3);
  assert.equal(first.remaining, 2);

  const second = rateLimit(key, 3, 60_000);
  assert.equal(second.allowed, true);
  assert.equal(second.remaining, 1);

  const third = rateLimit(key, 3, 60_000);
  assert.equal(third.allowed, true);
  assert.equal(third.remaining, 0);

  const fourth = rateLimit(key, 3, 60_000);
  assert.equal(fourth.allowed, false);
  assert.equal(fourth.remaining, 0);
  assert.ok(fourth.retryAfterSeconds >= 1);
});

test("keys are isolated from each other", () => {
  const a = uniqueKey("iso-a");
  const b = uniqueKey("iso-b");

  rateLimit(a, 1, 60_000);
  const blockedA = rateLimit(a, 1, 60_000);
  const firstB = rateLimit(b, 1, 60_000);

  assert.equal(blockedA.allowed, false);
  assert.equal(firstB.allowed, true);
});

test("window resets after expiry", async () => {
  const key = uniqueKey("reset");

  rateLimit(key, 1, 40);
  assert.equal(rateLimit(key, 1, 40).allowed, false);

  await new Promise((resolve) => setTimeout(resolve, 70));

  assert.equal(rateLimit(key, 1, 40).allowed, true);
});

test("clientIp prefers the first X-Forwarded-For entry", () => {
  const request = new Request("http://localhost", {
    headers: { "x-forwarded-for": "203.0.113.7, 10.0.0.1", "x-real-ip": "10.0.0.2" },
  });
  assert.equal(clientIp(request), "203.0.113.7");
});

test("clientIp falls back to X-Real-IP then unknown", () => {
  const realIp = new Request("http://localhost", { headers: { "x-real-ip": "198.51.100.9" } });
  assert.equal(clientIp(realIp), "198.51.100.9");

  const none = new Request("http://localhost");
  assert.equal(clientIp(none), "unknown");
});

test("rateLimitedMessage carries the retry hint", () => {
  const result = rateLimit(uniqueKey("msg"), 0, 5_000);
  const body = rateLimitedMessage(result);
  assert.equal(body.error, RATE_LIMIT_MESSAGE);
  assert.ok(body.retryAfterSeconds >= 1);
});
