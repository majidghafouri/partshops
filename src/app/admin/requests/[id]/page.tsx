import { notFound, redirect } from "next/navigation";
import Link from "next/link";
import { ClipboardList, User, Phone, MapPin, ArrowLeft, CheckCircle2 } from "lucide-react";
import { getSessionUser } from "@/lib/auth";
import { getRequestForAdmin } from "@/lib/db";
import {
  REQUEST_STATUS_CLASSES,
  REQUEST_STATUS_LABELS,
  formatDate,
} from "@/lib/status";
import { formatPrice } from "@/lib/data";
import AttachmentGallery from "@/components/AttachmentGallery";

export const dynamic = "force-dynamic";

export default async function AdminRequestDetailPage({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  const user = await getSessionUser();
  if (!user) redirect("/auth/login?next=/admin");
  if (user.role !== "ADMIN") redirect("/admin");

  const request = await getRequestForAdmin(id);
  if (!request) notFound();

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
          <div className="flex flex-wrap items-center gap-2">
            <h1 className="text-xl font-black">
              {request.items.map((item) => item.title).join("، ")}
            </h1>
            <span className={`rounded-full px-2.5 py-1 text-[10px] font-bold ${REQUEST_STATUS_CLASSES[request.status]}`}>
              {REQUEST_STATUS_LABELS[request.status]}
            </span>
          </div>
          <p className="text-xs text-muted mt-1.5">
            ثبت شده در {formatDate(request.createdAt)} · {request.city ?? "—"}
          </p>
        </div>
        {request.closedAt && (
          <span className="rounded-full bg-success/10 text-success px-2.5 py-1 text-[10px] font-bold">
            <CheckCircle2 className="w-3 h-3" />
            تکمیل شده
          </span>
        )}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
        <div className="lg:col-span-2 space-y-4">
          <section className="rounded-2xl border border-border bg-surface p-5">
            <h2 className="font-bold text-sm flex items-center gap-2">
              <ClipboardList className="w-4 h-4 text-primary" />
              جزئیات درخواست
            </h2>
            <div className="mt-4 space-y-3">
              {request.items.map((item) => (
                <div key={item.id} className="rounded-xl border border-border bg-background/50 p-4">
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <p className="text-sm font-bold">
                        <span className="text-muted">{item.category.icon ?? "🔧"} </span>
                        {item.title}
                      </p>
                      <p className="text-[11px] text-muted mt-1">{item.category.name}</p>
                    </div>
                    <span className="rounded-lg bg-surface-hover px-2.5 py-1 text-[11px] font-bold">
                      × {new Intl.NumberFormat("fa-IR").format(item.quantity)}
                    </span>
                  </div>
                  <div className="mt-3 grid grid-cols-2 gap-2 text-[11px] text-muted">
                    {item.brand && <span>برند: {item.brand}</span>}
                    {item.partNumber && <span dir="ltr">کد فنی: {item.partNumber}</span>}
                    {item.description && <span className="col-span-2">توضیح: {item.description}</span>}
                    {item.notes && <span className="col-span-2">یادداشت: {item.notes}</span>}
                  </div>
                  <AttachmentGallery attachments={item.attachments} className="mt-3" />
                </div>
              ))}
              {request.notes && (
                <p className="mt-4 rounded-xl bg-warning/5 border border-warning/20 p-3 text-xs text-muted">
                  توضیحات کلی مشتری: {request.notes}
                </p>
              )}
              <AttachmentGallery attachments={request.attachments} className="mt-4" />
            </div>
          </section>

          <section className="rounded-2xl border border-border bg-surface p-5">
            <h2 className="font-bold text-sm flex items-center gap-2">
              <User className="w-4 h-4 text-primary" />
              اطلاعات مشتری
            </h2>
            <div className="mt-4 space-y-2 text-xs">
              <div className="flex justify-between gap-3">
                <dt className="text-muted">نام</dt>
                <dd className="font-medium">{request.customer.name}</dd>
              </div>
              <div className="flex justify-between gap-3">
                <dt className="text-muted">ایمیل / تلفن</dt>
                <dd className="font-medium text-muted dir-ltr">
                  {request.customer.phone ?? request.customer.phone ?? "—"}
                </dd>
              </div>
              <div className="flex justify-between gap-3">
                <dt className="text-muted">شهر</dt>
                <dd className="font-medium">{request.city ?? "—"}</dd>
              </div>
            </div>
            <div className="mt-4 rounded-xl border border-border bg-background/50 p-3">
              <p className="text-[10px] text-muted">آدرس تحویل</p>
              <p className="text-sm font-bold">{request.address}</p>
              {request.plateNumber && (
                <>
                  <p className="text-[10px] text-muted mt-2">پلاک</p>
                  <p className="text-sm font-bold text-muted dir-ltr">{request.plateNumber}</p>
                </>
              )}
              {request.carMake || request.carModel && (
                <>
                  <p className="text-[10px] text-muted mt-2">برند / مدل خودرو</p>
                  <p className="text-sm font-bold text-muted">
                    {`${request.carMake ?? ""} ${request.carModel ?? ""}`.trim()}
                  </p>
                </>
              )}
              {request.carYear && (
                <div className="mt-2">
                  <p className="text-[10px] text-muted">سال ساخت</p>
                  <p className="text-sm font-bold text-muted dir-ltr">
                    {new Intl.NumberFormat("fa-IR").format(request.carYear)}
                  </p>
                </div>
              )}
            </div>
          </section>
        </div>

        <aside className="space-y-4">
          <section className="rounded-2xl border border-border bg-surface p-5">
            <h2 className="font-bold text-sm flex items-center gap-2">
              <Phone className="w-4 h-4 text-primary" />
              پیشنهادها
            </h2>
            <div className="mt-3 text-2xl font-black text-primary">
              {new Intl.NumberFormat("fa-IR").format(request.offerCount)}
            </div>
            <p className="mt-1 text-[11px] text-muted">
              تعداد پیشنهادهای ثبت‌شده برای این درخواست.
            </p>
            {request.myOffer && (
              <div className="mt-3 rounded-xl border border-border bg-background/50 p-3">
                <p className="text-[11px] text-muted">پیشنهاد فروشنده پذیرفته‌شده</p>
                <p className="text-lg font-bold text-success dir-ltr mt-1">
                  {formatPrice(request.myOffer.totalPrice + request.myOffer.deliveryFee)}
                </p>
              </div>
            )}
            {request.acceptedSeller && (
              <div className="mt-3 rounded-xl border border-success/20 bg-success/5 p-3">
                <p className="text-[11px] text-success">فروشنده پذیرفته‌شده</p>
                <p className="text-sm font-bold mt-1">{request.acceptedSeller.shopName}</p>
                <p className="text-[10px] text-muted mt-1">
                  {request.acceptedSeller.city ?? "—"} · {new Intl.NumberFormat("fa-IR").format(request.acceptedSeller.totalSales)} فروش
                </p>
              </div>
            )}
          </section>

          <section className="rounded-2xl border border-border bg-surface p-5">
            <h2 className="font-bold text-sm flex items-center gap-2">
              <MapPin className="w-4 h-4 text-primary" />
              وضعیت سفارش
            </h2>
            <div className="mt-3 space-y-2 text-xs">
              <div className="flex justify-between gap-3">
                <dt className="text-muted">وضعیت فعلی</dt>
                <dd className={`font-medium ${REQUEST_STATUS_CLASSES[request.status]}`}>
                  {REQUEST_STATUS_LABELS[request.status]}
                </dd>
              </div>
              {request.acceptedOffer && (
                <div className="flex justify-between gap-3">
                  <dt className="text-muted">قیمت نهایی</dt>
                  <dd className="font-bold text-primary dir-ltr">
                    {formatPrice(request.acceptedOffer.totalPrice + request.acceptedOffer.deliveryFee)}
                  </dd>
                </div>
              )}
              {request.closedAt && (
                <div className="flex justify-between gap-3">
                  <dt className="text-muted">تاریخ تکمیل</dt>
                  <dd className="font-bold text-success">{formatDate(request.closedAt)}</dd>
                </div>
              )}
            </div>
          </section>
        </aside>
      </div>
    </div>
  );
}
