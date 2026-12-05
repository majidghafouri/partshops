import { NextResponse } from "next/server";
import { getSessionUser } from "@/lib/auth";
import { getUserDeliveryDefaults } from "@/lib/db";

export async function GET() {
  const user = await getSessionUser();
  if (!user) {
    return NextResponse.json({ error: "وارد حساب کاربری شوید" }, { status: 401 });
  }
  const defaults = await getUserDeliveryDefaults(user.id);
  return NextResponse.json({ defaults });
}
