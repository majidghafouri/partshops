import type { ReactNode } from "react";
import { redirect } from "next/navigation";
import Link from "next/link";
import {
  ArrowLeft,
  ChevronLeft,
  ChevronRight,
  Database,
  Lock,
  Search,
  ShieldCheck,
} from "lucide-react";
import { getSessionUser } from "@/lib/auth";
import {
  getDbTableData,
  listDbTables,
  isSecretColumn,
  normalizePageSize,
  type DbColumn,
} from "@/lib/db-browser";
import { writeAuditLog } from "@/lib/audit";
import { formatDate } from "@/lib/status";

export const metadata = {
  title: "دیتابیس | پنل مدیریت پارت شاپ",
};

export const dynamic = "force-dynamic";

const TABLE_LABELS: Record<string, string> = {
  User: "کاربران",
  Session: "نشست‌ها",
  OtpCode: "کدهای ورود",
  SellerProfile: "فروشندگان",
  Category: "دسته‌بندی‌ها",
  SellerCategory: "دسته‌های فروشنده",
  PartRequest: "درخواست‌ها",
  RequestItem: "اقلام درخواست",
  Offer: "پیشنهادها",
  Notification: "اعلان‌ها",
  Attachment: "پیوست‌ها",
  AuditLog: "گزارش فعالیت",
};

const PAGE_SIZE_OPTIONS = [25, 50, 100, 200];

function faNumber(value: number): string {
  return new Intl.NumberFormat("fa-IR").format(value);
}

function buildHref({
  table,
  page,
  q,
  size,
}: {
  table: string;
  page?: number;
  q?: string;
  size?: number;
}): string {
  const params = new URLSearchParams();
  params.set("table", table);
  if (q) params.set("q", q);
  if (size && size !== 50) params.set("size", String(size));
  if (page && page > 1) params.set("page", String(page));
  const query = params.toString();
  return `/admin/database${query ? `?${query}` : ""}`;
}

function renderCell(column: DbColumn, value: unknown): ReactNode {
  if (value === null || value === undefined) {
    return <span className="text-muted">—</span>;
  }
  if (isSecretColumn(column.name)) {
    return (
      <span className="text-muted tracking-[0.3em]" title="برای امنیت نمایش داده نمی‌شود">
        ••••••
      </span>
    );
  }
  if (value instanceof Date) {
    return (
      <span className="whitespace-nowrap" dir="ltr">
        {formatDate(value)}
      </span>
    );
  }
  if (typeof value === "boolean") {
    return value ? "بله" : "خیر";
  }
  if (typeof value === "bigint") {
    return <span dir="ltr">{value.toString()}</span>;
  }
  if (typeof value === "object") {
    const text = JSON.stringify(value);
    return (
      <code className="block max-w-[26rem] break-words text-[10px]" dir="ltr">
        {text.length > 200 ? `${text.slice(0, 200)}…` : text}
      </code>
    );
  }

  const text = String(value);
  const isDateColumn = column.dataType.includes("timestamp") || column.dataType === "date";
  if (isDateColumn && !Number.isNaN(Date.parse(text))) {
    return (
      <span className="whitespace-nowrap" dir="ltr">
        {formatDate(text)}
      </span>
    );
  }

  return (
    <span
      title={text}
      className="block max-w-[26rem] whitespace-pre-wrap break-words"
      dir="auto"
    >
      {text.length > 200 ? `${text.slice(0, 200)}…` : text}
    </span>
  );
}

export default async function AdminDatabasePage({
  searchParams,
}: {
  searchParams: Promise<{ table?: string; page?: string; q?: string; size?: string }>;
}) {
  const user = await getSessionUser();
  if (!user) redirect("/auth/login?next=/admin/database");
  if (user.role !== "ADMIN") redirect(user.role === "SELLER" ? "/seller/dashboard" : "/account/requests");

  const params = await searchParams;
  const tables = await listDbTables();

  const requestedTable = params.table ?? "";
  const activeTable =
    tables.find((table) => table.name === requestedTable)?.name ??
    tables.find((table) => table.name === "User")?.name ??
    tables[0]?.name ??
    null;

  const page = Number.parseInt(params.page ?? "", 10);
  const size = Number.parseInt(params.size ?? "", 10);
  const pageSize = normalizePageSize(Number.isFinite(size) ? size : undefined);
  const search = params.q ?? "";

  const data = activeTable
    ? await getDbTableData(activeTable, {
        page: Number.isFinite(page) ? page : 1,
        pageSize,
        search,
      })
    : null;

  if (params.table && activeTable) {
    await writeAuditLog({
      actor: user,
      action: "admin.db.view",
      targetType: "DbTable",
      targetId: activeTable,
      metadata: {
        search: search ? search.slice(0, 200) : null,
        page: Number.isFinite(page) ? page : 1,
      },
    });
  }

  return (
    <div className="max-w-7xl mx-auto px-4 py-8">
      <div className="mb-6">
        <Link
          href="/admin"
          className="inline-flex items-center gap-1.5 text-xs text-muted hover:text-foreground mb-2"
        >
          <ArrowLeft className="w-4 h-4" />
          بازگشت به پنل مدیریت
        </Link>
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-black flex items-center gap-2">
              <Database className="w-6 h-6 text-primary" />
              دیتابیس
            </h1>
            <p className="text-sm text-muted mt-1">
              مشاهده مستقیم جدول‌ها و داده‌ها — فقط خواندنی
            </p>
          </div>
          <span className="inline-flex items-center gap-2 rounded-full bg-success/10 text-success px-3 py-1.5 text-[11px] font-bold">
            <ShieldCheck className="w-4 h-4" />
            بدون دسترسی ویرایش
          </span>
        </div>
      </div>

      {tables.length === 0 ? (
        <div className="rounded-2xl border border-border bg-surface p-10 text-center text-sm text-muted">
          هیچ جدولی برای نمایش پیدا نشد.
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-[16rem_1fr] gap-4">
          <aside className="rounded-2xl border border-border bg-surface p-2 h-fit">
            <p className="px-3 py-2 text-[11px] font-bold text-muted">جدول‌ها</p>
            <nav className="space-y-1">
              {tables.map((table) => {
                const active = table.name === activeTable;
                return (
                  <Link
                    key={table.name}
                    href={buildHref({ table: table.name, size: pageSize })}
                    aria-current={active ? "page" : undefined}
                    className={`flex items-center justify-between gap-2 rounded-xl px-3 py-2 text-xs transition-colors ${
                      active
                        ? "bg-primary/10 text-primary font-bold"
                        : "text-muted hover:bg-surface-hover hover:text-foreground"
                    }`}
                  >
                    <span className="flex min-w-0 flex-col">
                      <span className="truncate">{TABLE_LABELS[table.name] ?? table.name}</span>
                      <span className="truncate text-[10px] font-mono opacity-70" dir="ltr">
                        {table.name}
                      </span>
                    </span>
                    <span
                      className="shrink-0 rounded-full bg-surface-hover px-2 py-0.5 text-[10px] font-bold"
                      dir="ltr"
                    >
                      {faNumber(table.rowCount)}
                    </span>
                  </Link>
                );
              })}
            </nav>
          </aside>

          <main className="min-w-0">
            {data ? (
              <section className="rounded-2xl border border-border bg-surface overflow-hidden">
                <div className="flex flex-col gap-3 border-b border-border p-4">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div>
                      <h2 className="text-sm font-black">
                        {TABLE_LABELS[data.table] ?? data.table}
                        <span className="ms-2 font-mono text-[11px] font-normal text-muted" dir="ltr">
                          {data.table}
                        </span>
                      </h2>
                      <p className="text-[11px] text-muted mt-1">
                        {faNumber(data.total)} ردیف
                        {data.sortColumn ? ` · مرتب‌شده بر اساس ${data.sortColumn}` : ""}
                      </p>
                    </div>
                    <form method="get" className="flex items-center gap-2">
                      <input type="hidden" name="table" value={data.table} />
                      <input type="hidden" name="size" value={String(data.pageSize)} />
                      <div className="relative">
                        <Search className="pointer-events-none absolute start-3 top-1/2 h-3.5 w-3.5 -translate-y-1/2 text-muted" />
                        <input
                          type="search"
                          name="q"
                          defaultValue={data.search}
                          placeholder="جستجو در همه ستون‌ها…"
                          className="h-9 w-52 rounded-xl border border-border bg-background ps-9 pe-3 text-xs outline-none focus:border-primary"
                        />
                      </div>
                      <button
                        type="submit"
                        className="h-9 rounded-xl bg-primary px-3 text-[11px] font-bold text-white hover:bg-primary-hover"
                      >
                        جستجو
                      </button>
                      {data.search ? (
                        <Link
                          href={buildHref({ table: data.table, size: data.pageSize })}
                          className="text-[11px] text-muted hover:text-error"
                        >
                          پاک کردن
                        </Link>
                      ) : null}
                    </form>
                  </div>

                  <div className="flex flex-wrap items-center gap-2">
                    <span className="text-[11px] text-muted">تعداد در صفحه:</span>
                    {PAGE_SIZE_OPTIONS.map((option) => (
                      <Link
                        key={option}
                        href={buildHref({ table: data.table, q: data.search, size: option })}
                        className={`rounded-lg px-2 py-1 text-[11px] font-bold transition-colors ${
                          option === data.pageSize
                            ? "bg-primary/10 text-primary"
                            : "text-muted hover:bg-surface-hover hover:text-foreground"
                        }`}
                      >
                        {faNumber(option)}
                      </Link>
                    ))}
                  </div>
                </div>

                <div className="overflow-x-auto">
                  <table className="w-full min-w-max text-right text-[11px]">
                    <thead className="bg-surface-hover/60">
                      <tr>
                        {data.columns.map((column) => (
                          <th
                            key={column.name}
                            title={`${column.name} · ${column.dataType}`}
                            className="whitespace-nowrap border-b border-border px-3 py-2 font-mono font-bold text-muted"
                            dir="ltr"
                          >
                            <span className="inline-flex items-center gap-1">
                              {column.name}
                              {isSecretColumn(column.name) ? (
                                <Lock className="h-3 w-3 text-warning" />
                              ) : null}
                            </span>
                          </th>
                        ))}
                      </tr>
                    </thead>
                    <tbody>
                      {data.rows.length === 0 ? (
                        <tr>
                          <td
                            colSpan={data.columns.length}
                            className="px-3 py-10 text-center text-muted"
                          >
                            داده‌ای یافت نشد.
                          </td>
                        </tr>
                      ) : (
                        data.rows.map((row, index) => (
                          <tr
                            key={String(row.id ?? index)}
                            className="border-b border-border/60 last:border-0 hover:bg-surface-hover/40"
                          >
                            {data.columns.map((column) => (
                              <td
                                key={column.name}
                                className="border-e border-border/40 px-3 py-2 align-top last:border-e-0"
                              >
                                {renderCell(column, row[column.name])}
                              </td>
                            ))}
                          </tr>
                        ))
                      )}
                    </tbody>
                  </table>
                </div>

                <div className="flex flex-wrap items-center justify-between gap-2 border-t border-border p-3 text-[11px]">
                  <span className="text-muted">
                    صفحه {faNumber(data.page)} از {faNumber(data.pageCount)}
                  </span>
                  <div className="flex items-center gap-2">
                    {data.page > 1 ? (
                      <Link
                        href={buildHref({
                          table: data.table,
                          page: data.page - 1,
                          q: data.search,
                          size: data.pageSize,
                        })}
                        className="inline-flex items-center gap-1 rounded-lg border border-border px-2.5 py-1.5 font-bold text-muted hover:border-primary/40 hover:text-primary"
                      >
                        <ChevronRight className="h-3.5 w-3.5" />
                        قبلی
                      </Link>
                    ) : (
                      <span className="inline-flex items-center gap-1 rounded-lg border border-border/50 px-2.5 py-1.5 font-bold text-muted/40">
                        <ChevronRight className="h-3.5 w-3.5" />
                        قبلی
                      </span>
                    )}
                    {data.page < data.pageCount ? (
                      <Link
                        href={buildHref({
                          table: data.table,
                          page: data.page + 1,
                          q: data.search,
                          size: data.pageSize,
                        })}
                        className="inline-flex items-center gap-1 rounded-lg border border-border px-2.5 py-1.5 font-bold text-muted hover:border-primary/40 hover:text-primary"
                      >
                        بعدی
                        <ChevronLeft className="h-3.5 w-3.5" />
                      </Link>
                    ) : (
                      <span className="inline-flex items-center gap-1 rounded-lg border border-border/50 px-2.5 py-1.5 font-bold text-muted/40">
                        بعدی
                        <ChevronLeft className="h-3.5 w-3.5" />
                      </span>
                    )}
                  </div>
                </div>
              </section>
            ) : (
              <div className="rounded-2xl border border-border bg-surface p-10 text-center text-sm text-muted">
                جدول انتخاب‌شده پیدا نشد.
              </div>
            )}
          </main>
        </div>
      )}
    </div>
  );
}
