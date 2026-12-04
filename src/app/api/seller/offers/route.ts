import { NextResponse } from "next/server";
import { getSessionUser } from "@/lib/auth";
import { getSellerAcceptedRequests, getSellerOffers } from "@/lib/db";

// A seller's own offers plus the requests they have won.
export async function GET() {
  const user = await getSessionUser();
  if (!user || user.role !== "SELLER" || !user.sellerProfileId) {
    return NextResponse.json({ error: "دسترسی غیرمجاز" }, { status: 403 });
  }

  const [offers, acceptedRequests] = await Promise.all([
    getSellerOffers(user.sellerProfileId),
    getSellerAcceptedRequests(user.sellerProfileId),
  ]);

  return NextResponse.json({
    offers: offers.map((offer) => ({
      id: offer.id,
      totalPrice: offer.totalPrice,
      deliveryFee: offer.deliveryFee,
      estimatedDeliveryHours: offer.estimatedDeliveryHours,
      note: offer.note,
      status: offer.status,
      createdAt: offer.createdAt.toISOString(),
      request: {
        id: offer.request.id,
        status: offer.request.status,
        createdAt: offer.request.createdAt.toISOString(),
        expiresAt: offer.request.expiresAt.toISOString(),
        city: offer.request.city,
        items: offer.request.items.map((item) => ({
          id: item.id,
          title: item.title,
          category: item.category,
        })),
      },
    })),
    acceptedRequests,
  });
}
