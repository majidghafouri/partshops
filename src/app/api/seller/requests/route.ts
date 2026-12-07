import { NextRequest, NextResponse } from "next/server";
import { getSessionUser, isApprovedSeller } from "@/lib/auth";
import { getAvailableRequestsForSeller, getSellerRequestsForSeller } from "@/lib/db";

// Default: open requests that match an approved seller's categories.
// scope=all: every request relevant to the seller across all statuses.
export async function GET(request: NextRequest) {
  const user = await getSessionUser();
  if (!isApprovedSeller(user)) {
    return NextResponse.json(
      { error: "فقط فروشندگان تایید شده به این بخش دسترسی دارند" },
      { status: 403 }
    );
  }

  const scope = request.nextUrl.searchParams.get("scope");
  const requests =
    scope === "all"
      ? await getSellerRequestsForSeller(user!.sellerProfileId!)
      : await getAvailableRequestsForSeller(user!.sellerProfileId!);

  return NextResponse.json({ requests });
}
