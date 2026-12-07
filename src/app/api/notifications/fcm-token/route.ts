import { NextRequest, NextResponse } from "next/server";
import { z } from "zod";
import { prisma } from "@/lib/prisma";
import { getSessionUser } from "@/lib/auth";

const schema = z.object({
  token: z.string().min(1, "توکن الزامی است"),
});

export async function POST(request: NextRequest) {
  const user = await getSessionUser();
  if (!user) {
    return NextResponse.json({ error: "ابتدا وارد شوید" }, { status: 401 });
  }

  const body = await request.json().catch(() => ({}));
  const parsed = schema.safeParse(body);
  if (!parsed.success) {
    return NextResponse.json({ error: "درخواست نامعتبر" }, { status: 400 });
  }

  const token = parsed.data.token;

  // A device FCM token is unique to the physical device, not to an account.
  // When a different user logs in on the same phone we must detach the token
  // from the previous owner first, otherwise the previous account keeps
  // receiving this device's notifications (e.g. seller getting a customer's
  // notifications after switching accounts).
  await prisma.$transaction([
    prisma.user.updateMany({
      where: { fcmToken: token, id: { not: user.id } },
      data: { fcmToken: null },
    }),
    prisma.user.update({
      where: { id: user.id },
      data: { fcmToken: token },
    }),
  ]);

  return NextResponse.json({ ok: true });
}

export async function DELETE() {
  const user = await getSessionUser();
  if (!user) {
    return NextResponse.json({ error: "ابتدا وارد شوید" }, { status: 401 });
  }

  await prisma.user.update({
    where: { id: user.id },
    data: { fcmToken: null },
  });

  return NextResponse.json({ ok: true });
}
