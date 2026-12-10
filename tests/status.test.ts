import test from "node:test";
import assert from "node:assert/strict";
import { formatCountdown, remainingSeconds } from "../src/lib/status";

test("remainingSeconds counts down and clamps at zero", () => {
  const now = 1_700_000_000_000;

  assert.equal(remainingSeconds(new Date(now + 90_000), now), 90);
  assert.equal(remainingSeconds(new Date(now + 1_500), now), 1);
  assert.equal(remainingSeconds(new Date(now - 5_000), now), 0);
  assert.equal(remainingSeconds(new Date(now + 30_000).toISOString(), now), 30);
});

test("formatCountdown renders mm:ss with Persian digits", () => {
  assert.match(formatCountdown(0), /^[\u06F0-\u06F9]{2}:[\u06F0-\u06F9]{2}$/);
  assert.match(formatCountdown(125), /^[\u06F0-\u06F9]{2}:[\u06F0-\u06F9]{2}$/);
  assert.match(formatCountdown(3_599), /^[\u06F0-\u06F9]{2}:[\u06F0-\u06F9]{2}$/);
});
