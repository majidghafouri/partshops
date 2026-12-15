import { NextRequest, NextResponse } from "next/server";
import { z } from "zod";
import { prisma } from "@/lib/prisma";
import { getSessionUser, type SessionUser } from "@/lib/auth";
import { getConversationMessages } from "@/lib/db";
import { notifyUser } from "@/lib/notifications";
import { publishToUser } from "@/lib/realtime";

const messageSchema = z.object({
  sellerId: z.string().min(1),
  body: z.string().trim().min(1).max(1000),
});

type ChatContext = {
  requestId: string;
  sellerId: string;
  sellerUserId: string;
  sellerName: string;
  customerId: string;
  firstItem: string;
  isCustomer: boolean;
  canSend: boolean;
};

async function resolveChat(
  requestId: string,
  sellerId: string,
  user: SessionUser,
): Promise<{ context?: ChatContext; status?: number; error?: string }> {
  const dbRequest = await prisma.partRequest.findUnique({
    where: { id: requestId },
    select: {
      customerId: true,
      status: true,
      acceptedSellerId: true,
      items: { select: { title: true }, take: 1 },
      offers: { select: { sellerId: true } },
    },
  });
  if (!dbRequest) return { status: 404, error: "درخواست یافت نشد" };

  const seller = await prisma.sellerProfile.findUnique({
    where: { id: sellerId },
    select: { id: true, userId: true, shopName: true },
  });
  if (!seller) return { status: 404, error: "فروشنده یافت نشد" };

  const sellerHasOffer =
    dbRequest.acceptedSellerId === sellerId ||
    dbRequest.offers.some((offer) => offer.sellerId === sellerId);
  if (!sellerHasOffer) return { status: 403, error: "این فروشنده به درخواست دسترسی ندارد" };

  const isCustomer = user.role === "CUSTOMER" && dbRequest.customerId === user.id;
  const isSeller = user.sellerProfileId === sellerId && seller.userId === user.id;
  if (!isCustomer && !isSeller && user.role !== "ADMIN") {
    return { status: 403, error: "دسترسی غیرمجاز" };
  }

  return {
    context: {
      requestId,
      sellerId,
      sellerUserId: seller.userId,
      sellerName: seller.shopName,
      customerId: dbRequest.customerId,
      firstItem: dbRequest.items[0]?.title ?? "درخواست قطعه",
      isCustomer,
      canSend: dbRequest.status !== "CANCELLED" && dbRequest.status !== "EXPIRED",
    },
  };
}

export async function GET(request: NextRequest, { params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const user = await getSessionUser();
  if (!user) return NextResponse.json({ error: "ابتدا وارد شوید" }, { status: 401 });

  const sellerId = new URL(request.url).searchParams.get("sellerId") ?? "";
  if (!sellerId) return NextResponse.json({ error: "فروشنده مشخص نشده است" }, { status: 400 });

  const { context, status, error } = await resolveChat(id, sellerId, user);
  if (!context) return NextResponse.json({ error }, { status: status ?? 403 });

  const messages = await getConversationMessages(id, sellerId, user.id);
  return NextResponse.json({
    messages,
    sellerId,
    sellerName: context.sellerName,
    canSend: context.canSend,
  });
}

export async function POST(request: NextRequest, { params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const user = await getSessionUser();
  if (!user) return NextResponse.json({ error: "ابتدا وارد شوید" }, { status: 401 });

  const body = await request.json().catch(() => ({}));
  const parsed = messageSchema.safeParse(body);
  if (!parsed.success) {
    return NextResponse.json({ error: "متن پیام باید ۱ تا ۱۰۰۰ کاراکتر باشد" }, { status: 400 });
  }

  try {
    const { context, status, error } = await resolveChat(id, parsed.data.sellerId, user);
    if (!context) return NextResponse.json({ error }, { status: status ?? 403 });
    if (!context.canSend) return NextResponse.json({ error: "این درخواست بسته شده است" }, { status: 400 });

    const conversation = await prisma.conversation.upsert({
      where: { requestId_sellerId: { requestId: id, sellerId: context.sellerId } },
      update: { updatedAt: new Date() },
      create: { requestId: id, sellerId: context.sellerId },
      select: { id: true },
    });

    const message = await prisma.message.create({
      data: {
        conversationId: conversation.id,
        senderId: user.id,
        body: parsed.data.body,
      },
      select: { id: true, body: true, createdAt: true },
    });

    const recipientId = context.isCustomer ? context.sellerUserId : context.customerId;
    if (recipientId !== user.id) {
      await notifyUser({
        userId: recipientId,
        type: "NEW_MESSAGE",
        title: "پیام جدید درباره سفارش",
        message: `پیام جدیدی درباره «${context.firstItem}» دریافت کردید.`,
        requestId: id,
      });
      publishToUser(recipientId, {
        type: "new_message",
        title: "پیام جدید",
        message: `پیام جدیدی درباره «${context.firstItem}» دریافت کردید.`,
        requestId: id,
      });
    }

    return NextResponse.json({
      message: {
        id: message.id,
        body: message.body,
        createdAt: message.createdAt.toISOString(),
        senderName: user.name,
        isMine: true,
        isSeller: Boolean(user.sellerProfileId),
      },
    });
  } catch (error) {
    console.error("Send message error:", error);
    return NextResponse.json({ error: "خطای داخلی سرور" }, { status: 500 });
  }
}
