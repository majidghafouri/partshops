import { NextResponse } from "next/server";
import { getSessionUser, isApprovedSeller } from "@/lib/auth";
import { getAvailableRequestsForSeller } from "@/lib/db";

// Open requests that match an approved seller's categories.
export async function GET() {
  const user = await getSessionUser();
  if (!isApprovedSeller(user)) {
    return NextResponse.json(
      { error: "فقط فروشندگان تایید شده به این بخش دسترسی دارند" },
      { status: 403 }
    );
  }

  const requests = await getAvailableRequestsForSeller(user!.sellerProfileId!);
  return NextResponse.json({ requests });
}
