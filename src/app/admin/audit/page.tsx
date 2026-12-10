import { redirect } from "next/navigation";
import Link from "next/link";
import { ArrowRight, ScrollText } from "lucide-react";
import { getSessionUser } from "@/lib/auth";
import { prisma } from "@/lib/prisma";
import { formatDate } from "@/lib/status";

export const metadata = {
  title: "گزارش فعالیت مدیران | پارت شاپ",
};

export const dynamic = "force-dynamic";

const ACTION_LABELS: Record<string, string> = {
  "admin.login": "ورود مدیر",
  "seller.approve": "تایید فروشنده",
  "seller.reject": "رد فروشنده",
  "seller.suspend": "تعلیق فروشنده",
  "seller.reactivate": "فعال‌سازی فروشنده",
  "category.create": "ایجاد دسته‌بندی",
  "category.update": "ویرایش دسته‌بندی",
  "category.delete": "حذف دسته‌بندی",
};

export default async function AdminAuditPage() {
  const user = await getSessionUser();
  if (!user) redirect("/auth/login?next=/admin/audit");
  if (user.role !== "ADMIN") redirect(user.role === "SELLER" ? "/seller/dashboard" : "/account/requests");

  const logs = await prisma.auditLog.findMany({
    orderBy: { createdAt: "desc" },
    take: 200,
  });

  return (
    <div className="max-w-5xl mx-auto px-4 py-8">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6">
        <div>
          <h1 className="text-2xl font-black flex items-center gap-2">
            <ScrollText className="w-6 h-6 text-primary" />
            گزارش فعالیت مدیران
          </h1>
          <p className="text-sm text-muted mt-1">۲۰۰ رویداد آخر مدیریتی ثبت‌شده در سیستم.</p>
        </div>
        <Link
          href="/admin"
          className="inline-flex items-center gap-2 rounded-xl border border-border bg-surface px-3 py-2 text-[11px] font-bold text-muted hover:border-primary/40 hover:text-primary transition-colors"
        >
          <ArrowRight className="w-4 h-4" />
          بازگشت به پنل
        </Link>
      </div>

      <div className="rounded-2xl border border-border bg-surface overflow-hidden">
        {logs.length === 0 ? (
          <p className="py-10 text-center text-xs text-muted">هنوز رویدادی ثبت نشده است.</p>
        ) : (
          <div className="divide-y divide-border">
            {logs.map((log) => (
              <div key={log.id} className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 p-3">
                <div className="min-w-0">
                  <p className="text-xs font-bold">{ACTION_LABELS[log.action] ?? log.action}</p>
                  <p className="text-[10px] text-muted mt-1 break-all">
                    {log.actorEmail ?? log.actorId ?? "—"}
                    {log.targetType ? ` · ${log.targetType}` : ""}
                    {log.targetId ? ` · ${log.targetId}` : ""}
                    {log.ip ? ` · ${log.ip}` : ""}
                  </p>
                  {log.metadata ? (
                    <code className="mt-1 block whitespace-pre-wrap break-all text-[10px] text-muted/80">
                      {JSON.stringify(log.metadata)}
                    </code>
                  ) : null}
                </div>
                <span className="shrink-0 text-[10px] text-muted">{formatDate(log.createdAt)}</span>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
