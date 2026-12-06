import { notFound, redirect } from "next/navigation";
import Link from "next/link";
import { Store, Clock, Phone, Mail, ShieldCheck, ArrowLeft } from "lucide-react";
import { getSessionUser } from "@/lib/auth";
import { prisma } from "@/lib/prisma";
import { getSellerOffers, getSellerAcceptedRequests } from "@/lib/db";
import { formatPrice } from "@/lib/data";
import { SELLER_STATUS_CLASSES, SELLER_STATUS_LABELS, REQUEST_STATUS_CLASSES, REQUEST_STATUS_LABELS, formatDate } from "@/lib/status";

export const dynamic = "force-dynamic";

export default async function AdminSellerDetailPage({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  const user = await getSessionUser();
  if (!user) redirect("/auth/login?next=/admin");
  if (user.role !== "ADMIN") redirect("/admin");

  const seller = await prisma.sellerProfile.findUnique({
    where: { id },
    include: {
      user: { select: { id: true, name: true, email: true, phone: true, city: true, createdAt: true } },
      categories: {
        include: { category: { select: { id: true, name: true, icon: true } } },
      },
      _count: { select: { offers: true, acceptedRequests: true } },
    },
  });

  if (!seller) notFound();

  const [offers, acceptedRequests] = await Promise.all([
    getSellerOffers(seller.id),
    getSellerAcceptedRequests(seller.id),
  ]);

  return (
    <div className="max-w-7xl mx-auto px-4 py-8">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6">
        <div>
          <Link
            href="/admin"
            className="inline-flex items-center gap-1.5 text-xs text-muted hover:text-foreground mb-2"
          >
            <ArrowLeft className="w-4 h-4" />
            بازگشت به پنل مدیریت
          </Link>
          <h1 className="text-2xl font-black">{seller.shopName}</h1>
          <p className="text-sm text-muted mt-1">
            {seller.user.email ? <span className="flex items-center gap-1"><Mail className="w-3 h-3" /> {seller.user.email}</span> : null}
            {seller.user.phone ? <span className="flex items-center gap-1 ml-2"><Phone className="w-3 h-3" /> {seller.user.phone}</span> : null}
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <span className={`rounded-full px-2.5 py-1 text-[10px] font-bold ${SELLER_STATUS_CLASSES[seller.status]}`}>
            <ShieldCheck className="w-3 h-3" />
            {SELLER_STATUS_LABELS[seller.status]}
          </span>
          <span className="rounded-full bg-surface-hover px-2.5 py-1 text-[10px] font-bold text-muted">
            <Clock className="w-3 h-3" />
            ثبت: {formatDate(seller.user.createdAt)}
          </span>
        </div>
      </div>

      <div className="grid grid-cols-2 lg:grid-cols-4 gap-3 mb-6">
        {[
          { label: "پیشنهاد‌ها", value: seller._count.offers, icon: Store, color: "text-primary" },
          { label: "سفارش‌های پذیرفته‌شده", value: seller._count.acceptedRequests, icon: ShieldCheck, color: "text-success" },
        ].map((stat) => {
          const Icon = stat.icon;
          return (
            <div key={stat.label} className="rounded-2xl border border-border bg-surface p-4">
              <Icon className={`w-5 h-5 ${stat.color}`} />
              <p className="mt-3 text-2xl font-black">{new Intl.NumberFormat("fa-IR").format(stat.value)}</p>
              <p className="text-[11px] text-muted mt-1">{stat.label}</p>
            </div>
          );
        })}
      </div>

      <section className="rounded-2xl border border-border bg-surface p-5 mb-6">
        <h2 className="text-lg font-black mb-4">مشخصات فروشگاه</h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-xs">
          <div className="rounded-xl border border-border bg-background/50 p-3">
            <p className="text-[10px] text-muted">نام فروشگاه</p>
            <p className="text-sm font-bold">{seller.shopName}</p>
          </div>
          <div className="rounded-xl border border-border bg-background/50 p-3">
            <p className="text-[10px] text-muted">ملکیت</p>
            <p className="text-sm font-bold">{seller.user.name}</p>
          </div>
          <div className="rounded-xl border border-border bg-background/50 p-3">
            <p className="text-[10px] text-muted">شهر</p>
            <p className="text-sm font-bold text-muted">{seller.city ?? seller.user.city ?? "ثبت نشده"}</p>
          </div>
          <div className="rounded-xl border border-border bg-background/50 p-3">
            <p className="text-[10px] text-muted">آدرس</p>
            <p className="text-sm font-bold text-muted">{seller.address ?? "ثبت نشده"}</p>
          </div>
          <div className="col-span-2 rounded-xl border border-border bg-background/50 p-3">
            <p className="text-[10px] text-muted">توضیحات</p>
            <p className="text-sm font-bold text-muted">{seller.description ?? "توضیحی ثبت نشده"}</p>
          </div>
        </div>
        {seller.categories.length > 0 && (
          <div className="mt-4">
            <p className="text-[10px] text-muted font-medium mb-2">دسته‌بندی‌های فعال:</p>
            <div className="flex flex-wrap gap-2">
              {seller.categories.map((sc) => (
                <span
                  key={sc.category.id}
                  className="rounded bg-surface-hover px-2.5 py-1 text-[10px] text-muted flex items-center gap-1"
                >
                  {sc.category.icon ? <span>{sc.category.icon}</span> : null}
                  {sc.category.name}
                </span>
              ))}
            </div>
          </div>
        )}
      </section>

      <section className="rounded-2xl border border-border bg-surface p-5 mb-6">
        <div className="flex items-center justify-between gap-3 mb-4">
          <h2 className="text-lg font-black">پیشنهاد‌های فروشنده</h2>
          <span className="text-[11px] text-muted">
            {new Intl.NumberFormat("fa-IR").format(offers.length)} پیشنهاد
          </span>
        </div>
        {offers.length === 0 ? (
          <p className="py-6 text-center text-xs text-muted">پیشنذابی ثبت نشده است.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-xs">
              <thead className="text-muted text-right">
                <tr className="border-b border-border">
                  <th className="py-2 px-2 font-medium">درخواست</th>
                  <th className="py-2 px-2 font-medium">قیمت کل</th>
                  <th className="py-2 px-2 font-medium">هزینه ارسال</th>
                  <th className="py-2 px-2 font-medium">وضعیت</th>
                  <th className="py-2 px-2 font-medium">تاریخ</th>
                </tr>
              </thead>
              <tbody>
                {offers.map((offer) => (
                  <tr key={offer.id} className="border-b border-border/60 last:border-0">
                    <td className="py-2.5 px-2 max-w-64">
                      <p className="truncate font-medium">{offer.request.items.map((item) => item.title).join("، ")}</p>
                    </td>
                    <td className="py-2.5 px-2 text-[11px] font-bold text-primary dir-ltr">
                      {formatPrice(offer.totalPrice)}
                    </td>
                    <td className="py-2.5 px-2 text-[11px] text-muted dir-ltr">
                      {formatPrice(offer.deliveryFee)}
                    </td>
                    <td className="py-2.5 px-2">
                      <span className={`rounded-full px-2 py-0.5 text-[9px] font-bold ${getOfferStatusClass(offer.status)}`}>
                        {offer.status}
                      </span>
                    </td>
                    <td className="py-2.5 px-2 text-[10px] text-muted">{formatDate(offer.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <section className="rounded-2xl border border-border bg-surface p-5">
        <div className="flex items-center justify-between gap-3 mb-4">
          <h2 className="text-lg font-black">سفارش‌های پذیرفته‌شده</h2>
          <span className="text-[11px] text-muted">
            {new Intl.NumberFormat("fa-IR").format(acceptedRequests.length)} سفارش
          </span>
        </div>
        {acceptedRequests.length === 0 ? (
          <p className="py-6 text-center text-xs text-muted">سفارشی پذیرفته نشده است.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-xs">
              <thead className="text-muted text-right">
                <tr className="border-b border-border">
                  <th className="py-2 px-2 font-medium">درخواست</th>
                  <th className="py-2 px-2 font-medium">مشتری</th>
                  <th className="py-2 px-2 font-medium">شهر</th>
                  <th className="py-2 px-2 font-medium">وضعیت</th>
                  <th className="py-2 px-2 font-medium">تاریخ</th>
                </tr>
              </thead>
              <tbody>
                {acceptedRequests.map((request) => (
                  <tr key={request.id} className="border-b border-border/60 last:border-0">
                    <td className="py-2.5 px-2 max-w-64">
                      <p className="truncate font-medium">{request.items.map((item) => item.title).join("، ")}</p>
                    </td>
                    <td className="py-2.5 px-2 text-muted">{request.customer.name}</td>
                    <td className="py-2.5 px-2 text-muted">{request.city ?? "—"}</td>
                    <td className="py-2.5 px-2">
                      <span className={`rounded-full px-2 py-0.5 text-[9px] font-bold ${REQUEST_STATUS_CLASSES[request.status]}`}>
                        {REQUEST_STATUS_LABELS[request.status]}
                      </span>
                    </td>
                    <td className="py-2.5 px-2 text-[10px] text-muted">{formatDate(request.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}

function getOfferStatusClass(status: string) {
  const classes: Record<string, string> = {
    PENDING: "text-warning",
    ACCEPTED: "text-success",
    REJECTED: "text-danger",
    WITHDRAWN: "text-muted",
  };
  return classes[status] ?? "text-muted";
}
