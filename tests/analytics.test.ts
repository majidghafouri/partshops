import test from "node:test";
import assert from "node:assert/strict";
import { summarizeSellerOffers } from "../src/lib/analytics";

test("summarizeSellerOffers computes totals, rate, earnings and response time", () => {
  const now = new Date("2026-03-15T12:00:00.000Z");
  const summary = summarizeSellerOffers(
    [
      {
        status: "ACCEPTED",
        totalPrice: 100,
        deliveryFee: 10,
        createdAt: "2026-01-10T00:05:00.000Z",
        requestCreatedAt: "2026-01-10T00:00:00.000Z",
      },
      {
        status: "PENDING",
        totalPrice: 50,
        deliveryFee: 5,
        createdAt: "2026-02-10T00:10:00.000Z",
        requestCreatedAt: "2026-02-10T00:00:00.000Z",
      },
      {
        status: "REJECTED",
        totalPrice: 30,
        deliveryFee: 3,
        createdAt: "2026-03-10T00:15:00.000Z",
        requestCreatedAt: "2026-03-10T00:00:00.000Z",
      },
      {
        status: "WITHDRAWN",
        totalPrice: 20,
        deliveryFee: 2,
        createdAt: "2026-03-11T00:20:00.000Z",
        requestCreatedAt: "2026-03-11T00:00:00.000Z",
      },
    ],
    now,
  );

  assert.equal(summary.totalOffers, 4);
  assert.equal(summary.acceptedOffers, 1);
  assert.equal(summary.pendingOffers, 1);
  assert.equal(summary.rejectedOffers, 2);
  assert.equal(summary.acceptanceRate, 25);
  assert.equal(summary.earnings, 110);
  assert.equal(summary.avgResponseMinutes, 13);
  assert.equal(summary.monthly.length, 6);
  assert.equal(summary.monthly[5].key, "2026-03");
  assert.equal(summary.monthly[5].offers, 2);
  assert.equal(summary.monthly[5].accepted, 0);
});

test("summarizeSellerOffers handles empty input", () => {
  const summary = summarizeSellerOffers([], new Date("2026-03-15T12:00:00.000Z"));
  assert.equal(summary.totalOffers, 0);
  assert.equal(summary.acceptanceRate, 0);
  assert.equal(summary.earnings, 0);
  assert.equal(summary.avgResponseMinutes, 0);
  assert.equal(summary.monthly.length, 6);
  assert.ok(summary.monthly.every((month) => month.offers === 0));
});
