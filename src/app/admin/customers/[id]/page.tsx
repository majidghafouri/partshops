import { notFound, redirect } from "next/navigation";
import Link from "next/link";
import { User, Clock, Phone, Mail, ClipboardList, ArrowLeft } from "lucide-react";
import { getSessionUser } from "@/lib/auth";
import { prisma } from "@/lib/prisma";
import { getCustomerRequests } from "@/lib/db";
import { formatDate } from "@/lib/status";
import { REQUEST_STATUS_CLASSES, REQUEST_STATUS_LABELS } from "@/lib/status";

export const dynamic = "force-dynamic";

export default async function AdminCustomerDetailPage({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  const user = await getSessionUser();
  if (!user) redirect("/auth/login?next=/admin/customers");
  if (user.role !== "ADMIN") redirect("/admin");

  const customer = await prisma.user.findUnique({
    where: { id },
    select: {
      id: true,
      name: true,
      email: true,
      phone: true,
      city: true,
      role: true,
      createdAt: true,
      updatedAt: true,
      _count: { select: { requests: true, notifications: true } },
    },
  });

  if (!customer || customer.role !== "CUSTOMER") notFound();

  const requests = await getCustomerRequests(customer.id);

  return (
    <div className="max-w-7xl mx-auto px-4 py-8">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6">
        <div>
          <Link
            href="/admin/customers"
            className="inline-flex items-center gap-1.5 text-xs text-muted hover:text-foreground mb-2"
          >
            <ArrowLeft className="w-4 h-4" />
            بازگشت به لیست مشتریان
          </Link>
          <h1 className="text-2xl font-black">{customer.name}</h1>
          <p className="text-sm text-muted mt-1">
            {customer.email ? <span className="flex items-center gap-1"><Mail className="w-3 h-3" /> {customer.email}</span> : null}
            {customer.phone ? <span className="flex items-center gap-1 ml-2"><Phone className="w-3 h-3" /> {customer.phone}</span> : null}
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <span className="rounded-full bg-success/10 text-success px-2.5 py-1 text-[10px] font-bold">
            <User className="w-3 h-3" />
            مشتری
          </span>
          <span className="rounded-full bg-surface-hover px-2.5 py-1 text-[10px] font-bold text-muted">
            <Clock className="w-3 h-3" />
            ثبت: {formatDate(customer.createdAt)}
          </span>
        </div>
      </div>

      <div className="grid grid-cols-2 lg:grid-cols-4 gap-3 mb-6">
        {[
          { label: "درخواست‌ها", value: customer._count.requests, icon: ClipboardList, color: "text-primary" },
          { label: "اعلان‌ها", value: customer._count.notifications, icon: Mail, color: "text-muted" },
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
        <div className="flex items-center justify-between gap-3 mb-4">
          <h2 className="text-lg font-black">درخواست‌های مشتری</h2>
          <span className="text-[11px] text-muted">
            {new Intl.NumberFormat("fa-IR").format(requests.length)} درخواست
          </span>
        </div>
        {requests.length === 0 ? (
          <p className="py-6 text-center text-xs text-muted">درخواستی ثبت نشده است.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-xs">
              <thead className="text-muted text-right">
                <tr className="border-b border-border">
                  <th className="py-2 px-2 font-medium">قطعات</th>
                  <th className="py-2 px-2 font-medium">شهر</th>
                  <th className="py-2 px-2 font-medium">پیشنهاد</th>
                  <th className="py-2 px-2 font-medium">وضعیت</th>
                  <th className="py-2 px-2 font-medium">تاریخ</th>
                  <th className="py-2 px-2 font-medium">عملیات</th>
                </tr>
              </thead>
              <tbody>
                {requests.map((request) => (
                  <tr key={request.id} className="border-b border-border/60 last:border-0">
                    <td className="py-2.5 px-2 max-w-64">
                      <p className="truncate font-medium">{request.items.map((item) => item.title).join("، ")}</p>
                    </td>
                    <td className="py-2.5 px-2 text-muted">{request.city ?? "—"}</td>
                    <td className="py-2.5 px-2">{new Intl.NumberFormat("fa-IR").format(request.offerCount)}</td>
                    <td className="py-2.5 px-2">
                      <span className={`rounded-full px-2 py-0.5 text-[9px] font-bold ${REQUEST_STATUS_CLASSES[request.status]}`}>
                        {REQUEST_STATUS_LABELS[request.status]}
                      </span>
                    </td>
                    <td className="py-2.5 px-2 text-[10px] text-muted">{formatDate(request.createdAt)}</td>
                    <td className="py-2.5 px-2">
                      <Link
                        href={`/admin/requests/${request.id}`}
                        className="inline-flex items-center gap-1 rounded-lg bg-primary/10 px-2 py-1 text-[9px] font-bold text-primary hover:bg-primary/20"
                      >
                        <ClipboardList className="w-3 h-3" />
                        مشاهده
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <section className="rounded-2xl border border-border bg-surface p-5">
        <h2 className="text-lg font-black mb-4">مشخصات حساب</h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-xs">
          <div className="rounded-xl border border-border bg-background/50 p-3">
            <p className="text-[10px] text-muted">نام کامل</p>
            <p className="text-sm font-bold">{customer.name}</p>
          </div>
          <div className="rounded-xl border border-border bg-background/50 p-3">
            <p className="text-[10px] text-muted">ایمیل</p>
            <p className="text-sm font-bold text-muted">{customer.email ?? "ثبت نشده"}</p>
          </div>
          <div className="rounded-xl border border-border bg-background/50 p-3">
            <p className="text-[10px] text-muted">شماره تماس</p>
            <p className="text-sm font-bold text-muted dir-ltr">{customer.phone ?? "ثبت نشده"}</p>
          </div>
          <div className="rounded-xl border border-border bg-background/50 p-3">
            <p className="text-[10px] text-muted">شهر</p>
            <p className="text-sm font-bold text-muted">{customer.city ?? "ثبت نشده"}</p>
          </div>
          <div className="col-span-2 rounded-xl border border-border bg-background/50 p-3">
            <p className="text-[10px] text-muted">تاریخ عضویت</p>
            <p className="text-sm font-bold">{formatDate(customer.createdAt)}</p>
          </div>
          <div className="col-span-2 rounded-xl border border-border bg-background/50 p-3">
            <p className="text-[10px] text-muted">آخرین به‌روزرسانی</p>
            <p className="text-sm font-bold">{formatDate(customer.updatedAt)}</p>
          </div>
        </div>
      </section>
    </div>
  );
}
