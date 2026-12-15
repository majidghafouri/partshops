import test from "node:test";
import assert from "node:assert/strict";
import {
  EMPTY_SELLER_FILTERS,
  hasSellerFilters,
  parseSellerRequestFilters,
  sortSellerRequests,
} from "../src/lib/seller-filters";

test("parseSellerRequestFilters normalizes and clamps query params", () => {
  const filters = parseSellerRequestFilters({
    q: ["  متصلIST  ", "ignored"],
    categoryId: "cat-1<script>",
    city: "  تهران ".repeat(30),
    sort: "invalid",
    matching: "mine",
  });

  assert.equal(filters.q, "متصلIST");
  assert.equal(filters.categoryId, "cat-1script");
  assert.equal(filters.city.length, 80);
  assert.equal(filters.sort, "newest");
  assert.equal(filters.matching, "mine");
  assert.equal(hasSellerFilters(filters), true);
  assert.equal(hasSellerFilters(EMPTY_SELLER_FILTERS), false);
});

test("sortSellerRequests supports newest, expiring and offers", () => {
  const requests = [
    { id: "old", createdAt: "2026-01-01T00:00:00Z", expiresAt: "2026-01-05T00:00:00Z", offerCount: 1, hasMatchingCategory: true },
    { id: "new", createdAt: "2026-03-01T00:00:00Z", expiresAt: "2026-03-10T00:00:00Z", offerCount: 0, hasMatchingCategory: false },
    { id: "hot", createdAt: "2026-02-01T00:00:00Z", expiresAt: "2026-02-20T00:00:00Z", offerCount: 9, hasMatchingCategory: true },
  ];

  assert.deepEqual(sortSellerRequests(requests, "newest").map((item) => item.id), ["new", "hot", "old"]);
  assert.deepEqual(sortSellerRequests(requests, "oldest").map((item) => item.id), ["old", "hot", "new"]);
  assert.deepEqual(sortSellerRequests(requests, "expiring").map((item) => item.id), ["old", "hot", "new"]);
  assert.deepEqual(sortSellerRequests(requests, "offers").map((item) => item.id), ["hot", "old", "new"]);
  assert.equal(requests[0].id, "old");
});
