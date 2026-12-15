export type SellerRequestSort = "newest" | "oldest" | "expiring" | "offers";

export interface SellerRequestFilters {
  q: string;
  categoryId: string;
  city: string;
  carMake: string;
  carModel: string;
  brand: string;
  matching: "all" | "mine";
  sort: SellerRequestSort;
}

export const EMPTY_SELLER_FILTERS: SellerRequestFilters = {
  q: "",
  categoryId: "",
  city: "",
  carMake: "",
  carModel: "",
  brand: "",
  matching: "all",
  sort: "newest",
};

const SORTS = new Set<SellerRequestSort>(["newest", "oldest", "expiring", "offers"]);

function one(value: string | string[] | undefined): string {
  if (Array.isArray(value)) return value[0] ?? "";
  return value ?? "";
}

function clean(value: string): string {
  return value.trim().slice(0, 80);
}

export function parseSellerRequestFilters(
  input: Record<string, string | string[] | undefined>,
): SellerRequestFilters {
  const sort = one(input.sort);
  const matching = one(input.matching);
  return {
    q: clean(one(input.q)),
    categoryId: one(input.categoryId).replace(/[^a-zA-Z0-9_-]/g, "").slice(0, 64),
    city: clean(one(input.city)),
    carMake: clean(one(input.carMake)),
    carModel: clean(one(input.carModel)),
    brand: clean(one(input.brand)),
    matching: matching === "mine" ? "mine" : "all",
    sort: SORTS.has(sort as SellerRequestSort) ? (sort as SellerRequestSort) : "newest",
  };
}

export function hasSellerFilters(filters: SellerRequestFilters): boolean {
  return Boolean(
    filters.q || filters.categoryId || filters.city || filters.carMake ||
      filters.carModel || filters.brand || filters.matching === "mine"
  );
}

export interface SortableSellerRequest {
  createdAt: Date | string;
  expiresAt: Date | string;
  offerCount: number;
  hasMatchingCategory: boolean;
}

export function sortSellerRequests<T extends SortableSellerRequest>(
  requests: T[],
  sort: SellerRequestSort,
): T[] {
  const time = (value: Date | string) =>
    value instanceof Date ? value.getTime() : new Date(value).getTime();

  return [...requests].sort((a, b) => {
    if (sort === "oldest") return time(a.createdAt) - time(b.createdAt);
    if (sort === "expiring") return time(a.expiresAt) - time(b.expiresAt);
    if (sort === "offers") return b.offerCount - a.offerCount;
    return time(b.createdAt) - time(a.createdAt);
  });
}
