export type SellerOfferStatus = "PENDING" | "ACCEPTED" | "REJECTED" | "WITHDRAWN";

export interface SellerOfferRecord {
  status: SellerOfferStatus;
  totalPrice: number;
  deliveryFee: number;
  createdAt: Date | string;
  requestCreatedAt: Date | string;
}

export interface MonthlySellerTrend {
  key: string;
  label: string;
  offers: number;
  accepted: number;
  earnings: number;
}

export interface SellerAnalyticsSummary {
  totalOffers: number;
  pendingOffers: number;
  acceptedOffers: number;
  rejectedOffers: number;
  acceptanceRate: number;
  earnings: number;
  avgResponseMinutes: number;
  monthly: MonthlySellerTrend[];
}

function asDate(value: Date | string): Date {
  return value instanceof Date ? value : new Date(value);
}

function monthLabel(key: string): string {
  const [year, month] = key.split("-").map(Number);
  return new Intl.DateTimeFormat("fa-IR", { month: "short" }).format(new Date(year, month - 1, 1));
}

export function summarizeSellerOffers(
  offers: SellerOfferRecord[],
  now: Date = new Date(),
  months = 6,
): SellerAnalyticsSummary {
  let accepted = 0;
  let pending = 0;
  let rejected = 0;
  let earnings = 0;
  let responseTotal = 0;
  let responseCount = 0;

  const buckets = new Map<string, MonthlySellerTrend>();
  for (let offset = months - 1; offset >= 0; offset -= 1) {
    const date = new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth() - offset, 1));
    const key = date.toISOString().slice(0, 7);
    buckets.set(key, { key, label: monthLabel(key), offers: 0, accepted: 0, earnings: 0 });
  }

  for (const offer of offers) {
    const isAccepted = offer.status === "ACCEPTED";
    if (isAccepted) accepted += 1;
    else if (offer.status === "PENDING") pending += 1;
    else rejected += 1;

    if (isAccepted) earnings += offer.totalPrice + offer.deliveryFee;

    const created = asDate(offer.createdAt);
    const requestCreated = asDate(offer.requestCreatedAt);
    const responseMs = created.getTime() - requestCreated.getTime();
    if (Number.isFinite(responseMs) && responseMs >= 0) {
      responseTotal += responseMs;
      responseCount += 1;
    }

    const bucket = buckets.get(created.toISOString().slice(0, 7));
    if (bucket) {
      bucket.offers += 1;
      if (isAccepted) {
        bucket.accepted += 1;
        bucket.earnings += offer.totalPrice + offer.deliveryFee;
      }
    }
  }

  return {
    totalOffers: offers.length,
    pendingOffers: pending,
    acceptedOffers: accepted,
    rejectedOffers: rejected,
    acceptanceRate: offers.length === 0 ? 0 : Math.round((accepted / offers.length) * 100),
    earnings,
    avgResponseMinutes: responseCount === 0 ? 0 : Math.round(responseTotal / responseCount / 60000),
    monthly: [...buckets.values()],
  };
}
