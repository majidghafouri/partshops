import { NextRequest, NextResponse } from "next/server";
import { z } from "zod";
import { prisma } from "@/lib/prisma";
import { getSessionUser } from "@/lib/auth";
import { notifyUser } from "@/lib/notifications";
import { publishToUser } from "@/lib/realtime";

const reviewSchema = z.object({
  rating: z.number().int().min(1).max(5),
  comment: z.string().trim().max(500).optional(),
});

export async function GET(_request: NextRequest, { params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const user = await getSessionUser();
  if (!user) return NextResponse.json({ error: "ابتدا وارد شوید" }, { status: 401 });

  const review = await prisma.review.findUnique({
    where: { requestId: id },
    select: {
      id: true,
      requestId: true,
      sellerId: true,
      customerId: true,
      rating: true,
      comment: true,
      createdAt: true,
      customer: { select: { name: true } },
    },
  });
  if (!review) return NextResponse.json({ review: null });

  const allowed =
    review.customerId === user.id ||
    (user.sellerProfileId && review.sellerId === user.sellerProfileId) ||
    user.role === "ADMIN";
  if (!allowed) return NextResponse.json({ error: "دسترسی غیرمجاز" }, { status: 403 });

  return NextResponse.json({
    review: {
      ...review,
      createdAt: review.createdAt.toISOString(),
      customerName: review.customer.name,
    },
  });
}

export async function POST(request: NextRequest, { params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const user = await getSessionUser();
  if (!user || user.role !== "CUSTOMER") {
    return NextResponse.json({ error: "فقط مشتری می‌تواند امتیاز دهد" }, { status: 403 });
  }

  const body = await request.json().catch(() => ({}));
  const parsed = reviewSchema.safeParse(body);
  if (!parsed.success) {
    return NextResponse.json({ error: "امتیاز باید بین ۱ تا ۵ باشد" }, { status: 400 });
  }

  try {
    const dbRequest = await prisma.partRequest.findUnique({
      where: { id },
      select: {
        customerId: true,
        status: true,
        acceptedSellerId: true,
        acceptedSeller: { select: { userId: true, shopName: true } },
        items: { select: { title: true }, take: 1 },
      },
    });
    if (!dbRequest) return NextResponse.json({ error: "درخواست یافت نشد" }, { status: 404 });
    if (dbRequest.customerId !== user.id) {
      return NextResponse.json({ error: "دسترسی غیرمجاز" }, { status: 403 });
    }
    if (dbRequest.status !== "DELIVERED") {
      return NextResponse.json({ error: "فقط سفارش تحویل‌شده قابل امتیازدهی است" }, { status: 400 });
    }
    if (!dbRequest.acceptedSellerId || !dbRequest.acceptedSeller) {
      return NextResponse.json({ error: "فروشنده‌ای برای این درخواست تایید نشده است" }, { status: 400 });
    }

    const existing = await prisma.review.findUnique({ where: { requestId: id }, select: { id: true } });
    if (existing) {
      return NextResponse.json({ error: "قبلاً به این سفارش امتیاز داده‌اید" }, { status: 400 });
    }

    const review = await prisma.$transaction(async (tx) => {
      const created = await tx.review.create({
        data: {
          requestId: id,
          sellerId: dbRequest.acceptedSellerId!,
          customerId: user.id,
          rating: parsed.data.rating,
          comment: parsed.data.comment || null,
        },
      });
      const stats = await tx.review.aggregate({
        where: { sellerId: dbRequest.acceptedSellerId! },
        _avg: { rating: true },
        _count: { id: true },
      });
      await tx.sellerProfile.update({
        where: { id: dbRequest.acceptedSellerId! },
        data: {
          rating: Math.round((stats._avg.rating ?? 0) * 10) / 10,
          totalSales: stats._count.id,
        },
      });
      return created;
    });

    const firstItem = dbRequest.items[0]?.title ?? "درخواست قطعه";
    await notifyUser({
      userId: dbRequest.acceptedSeller.userId,
      type: "REVIEW_RECEIVED",
      title: "امتیاز جدید برای فروشگاه شما",
      message: `مشتری به سفارش «${firstItem}» امتیاز ${parsed.data.rating} از ۵ داد.`,
      requestId: id,
    });
    publishToUser(dbRequest.acceptedSeller.userId, {
      type: "review_received",
      title: "امتیاز جدید",
      message: `امتیاز ${parsed.data.rating} از ۵ برای سفارش «${firstItem}» ثبت شد.`,
      requestId: id,
    });

    return NextResponse.json({ review: { id: review.id, rating: review.rating } });
  } catch (error) {
    console.error("Create review error:", error);
    return NextResponse.json({ error: "خطای داخلی سرور" }, { status: 500 });
  }
}
