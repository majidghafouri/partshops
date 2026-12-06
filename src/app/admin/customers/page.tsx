import { redirect } from "next/navigation";
import Link from "next/link";
import { User, ArrowLeft } from "lucide-react";
import { getSessionUser } from "@/lib/auth";
import { prisma } from "@/lib/prisma";
import { formatDate } from "@/lib/status";

export const dynamic = "force-dynamic";

export default async function AdminCustomersPage() {
  const user = await getSessionUser();
  if (!user) redirect("/auth/login?next=/admin/customers");
  if (user.role !== "ADMIN") redirect("/admin");

  const customers = await prisma.user.findMany({
    where: { role: "CUSTOMER" },
    select: {
      id: true,
      name: true,
      email: true,
      phone: true,
      city: true,
      createdAt: true,
      _count: { select: { requests: true, notifications: true } },
    },
    orderBy: { createdAt: "desc" },
  });

  return (
    <div className="max-w-7xl mx-auto px-4 py-8">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6">
        <div>
          <h1 className="text-2xl font-black">مدیریت مشتریان</h1>
          <p className="text-sm text-muted mt-1">
            مشاهده لیست مشتریان، درخواست‌ها و مشخصات حساب کاربری.
          </p>
        </div>
        <Link
          href="/admin"
          className="inline-flex items-center gap-1.5 text-xs text-muted hover:text-foreground"
        >
          <ArrowLeft className="w-4 h-4" />
          بازگشت به پنل مدیریت
        </Link>
      </div>

      <div className="rounded-2xl border border-border bg-surface p-5">
        <div className="overflow-x-auto">
          <table className="w-full text-xs">
            <thead className="text-muted text-right">
              <tr className="border-b border-border">
                <th className="py-2.5 px-3 font-medium">نام مشتری</th>
                <th className="py-2.5 px-3 font-medium">ایمیل / تلفن</th>
                <th className="py-2.5 px-3 font-medium">شهر</th>
                <th className="py-2.5 px-3 font-medium">تعداد درخواست‌ها</th>
                <th className="py-2.5 px-3 font-medium">تاریخ ثبت‌نام</th>
                <th className="py-2.5 px-3 font-medium">عملیات</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-border/60">
              {customers.map((customer) => (
                <tr key={customer.id} className="hover:bg-background/50 transition-colors">
                  <td className="py-3 px-3">
                    <div className="flex items-center gap-2">
                      <div className="w-8 h-8 rounded-full bg-primary/10 flex items-center justify-center text-primary font-bold text-xs">
                        {customer.name?.charAt(0) ?? "؟"}
                      </div>
                      <div>
                        <p className="text-sm font-bold">{customer.name}</p>
                        <p className="text-[10px] text-muted">{customer.email ?? customer.phone ?? "—"}</p>
                      </div>
                    </div>
                  </td>
                  <td className="py-3 px-3 text-muted text-[11px]">
                    {customer.email ?? "—"}<br />
                    {customer.phone ?? "—"}
                  </td>
                  <td className="py-3 px-3 text-muted text-[11px]">
                    {customer.city ?? "—"}
                  </td>
                  <td className="py-3 px-3 text-[11px] font-medium">
                    {new Intl.NumberFormat("fa-IR").format(customer._count.requests)}
                  </td>
                  <td className="py-3 px-3 text-muted text-[11px]">
                    {formatDate(customer.createdAt)}
                  </td>
                  <td className="py-3 px-3">
                    <Link
                      href={`/admin/customers/${customer.id}`}
                      className="inline-flex items-center gap-1 rounded-lg bg-primary/10 px-2.5 py-1.5 text-[10px] font-bold text-primary hover:bg-primary/20"
                    >
                      <User className="w-3 h-3" />
                      جزئیات
                    </Link>
                  </td>
                </tr>
              ))}
              {customers.length === 0 && (
                <tr>
                  <td colSpan={6} className="py-10 text-center text-muted text-xs">
                    مشتری‌ای ثبت نشده است.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
