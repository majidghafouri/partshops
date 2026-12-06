import Link from "next/link";
import {
  ArrowLeft,
  BadgeCheck,
  ClipboardList,
  Clock,
  Download,
  PlusCircle,
  Send,
  ShieldCheck,
  Smartphone,
  Store,
  Truck,
  Users,
} from "lucide-react";
import { getSessionUser } from "@/lib/auth";
import { getCategoryTree, getCustomerRequests, getSellerProfileByUserId } from "@/lib/db";
import { REQUEST_STATUS_CLASSES, REQUEST_STATUS_LABELS, formatDate } from "@/lib/status";
import Countdown from "@/components/Countdown";
import LiveRefresh from "@/components/LiveRefresh";

export const dynamic = "force-dynamic";

export default async function HomePage() {
  const user = await getSessionUser();
  const categories = await getCategoryTree();
  const recentRequests = user?.role === "CUSTOMER" ? (await getCustomerRequests(user.id)).slice(0, 3) : [];
  const sellerProfile =
    user?.role === "SELLER" && user.sellerProfileId ? await getSellerProfileByUserId(user.id) : null;

  const appVersionRes = await fetch(`${process.env.NEXT_PUBLIC_APP_URL || "https://partshops.ir"}/api/app-version`, {
    cache: "no-store",
  });
  const appVersionJson = (await appVersionRes.json()) as { versionName?: string | null };
  const appVersion = appVersionJson?.versionName ?? "1.0.0";

  const toPersianDigits = (s: string) =>
    s.replace(/[0-9]/g, (d) => "۰۱۲۳۴۵۶۷۸۹"[+d]);

  return (
    <div>
      {user && <LiveRefresh />}

      <section className="relative overflow-hidden border-b border-border">
        <div className="absolute inset-0 bg-[radial-gradient(circle_at_top_left,rgba(249,115,22,0.18),transparent_45%),radial-gradient(circle_at_bottom_right,rgba(59,130,246,0.12),transparent_45%)]" />
        <div className="relative max-w-7xl mx-auto px-4 py-16 md:py-24">
          <div className="max-w-3xl">
            <span className="inline-flex items-center gap-2 rounded-full border border-primary/30 bg-primary/10 px-3 py-1.5 text-xs text-primary">
              <BadgeCheck className="w-4 h-4" />
              بازار درخواست قطعات یدکی خودرو
            </span>
            <h1 className="mt-5 text-3xl md:text-5xl font-black leading-tight">
              قطعه مورد نیازت رو بگو،
              <span className="text-primary"> فروشنده‌ها قیمت می‌دن</span>
            </h1>
            <p className="mt-4 text-sm md:text-base text-muted-foreground leading-relaxed max-w-2xl">
              درخواست قطعه را ثبت کنید تا در کمتر از ۳۰ دقیقه از فروشندگان معتبر و تاییدشده، پیشنهاد قیمت دریافت کنید.
              بهترین پیشنهاد را انتخاب کنید و سفارش را پیگیری کنید.
            </p>
            <div className="mt-7 flex flex-wrap items-center gap-3">
              <Link
                href="/request/new"
                className="inline-flex items-center gap-2 rounded-xl bg-primary px-6 py-3 text-sm font-bold text-white hover:bg-primary-hover transition-colors"
              >
                <PlusCircle className="w-5 h-5" />
                ثبت درخواست قطعه
              </Link>
              {!user && (
                <Link
                  href="/auth/register?role=seller"
                  className="inline-flex items-center gap-2 rounded-xl border border-border bg-surface px-6 py-3 text-sm font-bold hover:bg-surface-hover transition-colors"
                >
                  <Store className="w-5 h-5" />
                  فروشنده شوید
                </Link>
              )}
              {user?.role === "CUSTOMER" && (
                <Link
                  href="/account/requests"
                  className="inline-flex items-center gap-2 rounded-xl border border-border bg-surface px-6 py-3 text-sm font-bold hover:bg-surface-hover transition-colors"
                >
                  <ClipboardList className="w-5 h-5" />
                  درخواست‌های من
                </Link>
              )}
            </div>
          </div>

          {sellerProfile && (
            <div className="mt-10 max-w-xl rounded-2xl border border-border bg-surface p-5">
              <div className="flex items-center justify-between gap-3">
                <div>
                  <p className="text-sm font-bold">{sellerProfile.shopName}</p>
                  <p className="text-xs text-muted mt-1">
                    وضعیت فروشگاه:{" "}
                    {sellerProfile.status === "APPROVED"
                      ? "تایید شده"
                      : sellerProfile.status === "PENDING"
                        ? "در انتظار تایید"
                        : sellerProfile.status === "REJECTED"
                          ? "رد شده"
                          : "تعلیق شده"}
                  </p>
                </div>
                <Link
                  href="/seller/dashboard"
                  className="inline-flex items-center gap-1.5 text-xs font-bold text-primary hover:text-primary-hover"
                >
                  ورود به پنل
                  <ArrowLeft className="w-4 h-4" />
                </Link>
              </div>
            </div>
          )}
        </div>
      </section>

      <section className="max-w-7xl mx-auto px-4 py-10 md:py-14">
        <div className="relative overflow-hidden rounded-3xl border border-primary/25 bg-[linear-gradient(135deg,rgba(249,115,22,0.16),rgba(24,24,27,0.96)_38%,rgba(59,130,246,0.12))] p-6 md:p-8">
          <div className="absolute -left-10 -top-10 h-40 w-40 rounded-full bg-primary/20 blur-3xl" />
          <div className="absolute -bottom-10 left-1/3 h-40 w-40 rounded-full bg-blue-500/10 blur-3xl" />
          <div className="relative grid items-center gap-6 lg:grid-cols-[1fr_1fr_1fr]">
            <div>
              <span className="inline-flex items-center gap-2 rounded-full border border-primary/30 bg-black/20 px-3 py-1.5 text-xs font-bold text-primary">
                <Smartphone className="h-4 w-4" />
                اپلیکیشن اندروید پارت شاپ
              </span>
              <h2 className="mt-4 text-2xl md:text-4xl font-black leading-tight">
                درخواست قطعه، همیشه همراهت
              </h2>
              <p className="mt-3 max-w-xl text-sm md:text-base leading-7 text-muted-foreground">
                نسخه اندروید پارت شاپ را مستقیم دانلود کنید؛ سریع‌تر درخواست ثبت کنید، پیشنهادها را ببینید و وضعیت سفارش را در هر لحظه پیگیری کنید.
              </p>
              <div className="mt-6 flex flex-wrap items-center gap-3">
                <a
                  href="/downloads/partshop.apk"
                  className="inline-flex items-center gap-2 rounded-xl bg-primary px-6 py-3.5 text-sm font-bold text-white shadow-[0_10px_30px_rgba(249,115,22,0.28)] hover:bg-primary-hover transition-colors"
                >
                  <Download className="h-5 w-5" />
                  دانلود مستقیم اپلیکیشن
                </a>
                <div className="flex items-center gap-2 text-xs text-muted-foreground">
                  <span className="rounded-lg border border-border bg-black/20 px-2.5 py-1.5">Android</span>
                  <span className="rounded-lg border border-border bg-black/20 px-2.5 py-1.5">نسخه {toPersianDigits(appVersion)}</span>
                  <span className="rounded-lg border border-border bg-black/20 px-2.5 py-1.5">APK مستقیم</span>
                </div>
              </div>
            </div>

            <div className="mx-auto w-full max-w-[320px]">
              <div className="relative mx-auto rounded-[2.2rem] border border-white/10 bg-zinc-950 p-3 shadow-2xl shadow-black/40">
                <div className="absolute right-1/2 top-3 h-1.5 w-20 translate-x-1/2 rounded-full bg-white/15" />
                <div className="rounded-[1.7rem] border border-white/5 bg-[linear-gradient(180deg,#1f2937_0%,#111827_35%,#09090b_100%)] p-4 pt-7">
                  <div className="flex items-center justify-between">
                    <div className="flex items-center gap-2">
                      <div className="flex h-10 w-10 items-center justify-center rounded-2xl bg-primary text-base font-black text-white">پ</div>
                      <div>
                        <p className="text-sm font-bold text-white">پارت شاپ</p>
                        <p className="text-[10px] text-zinc-400">قطعه‌ی خودرو، سریع پیدا می‌شود</p>
                      </div>
                    </div>
                    <span className="rounded-full bg-emerald-500/15 px-2 py-1 text-[10px] font-bold text-emerald-400">آنلاین</span>
                  </div>

                  <div className="mt-5 rounded-2xl border border-white/10 bg-white/5 p-3">
                    <p className="text-[10px] text-zinc-400">درخواست فعال</p>
                    <p className="mt-1 text-sm font-bold text-white">لنت ترمز جلو پژو ۲۰۶</p>
                    <div className="mt-3 flex items-center justify-between text-[10px]">
                      <span className="text-zinc-400">۳ پیشنهاد جدید</span>
                      <span className="font-bold text-primary">مشاهده</span>
                    </div>
                  </div>

                  <div className="mt-3 space-y-2">
                    {["ثبت درخواست در چند ثانیه", "مقایسه پیشنهاد فروشندگان", "پیگیری وضعیت سفارش"].map((item) => (
                      <div key={item} className="flex items-center gap-2 rounded-xl bg-black/25 px-3 py-2.5">
                        <span className="h-2 w-2 rounded-full bg-primary" />
                        <span className="text-[11px] text-zinc-200">{item}</span>
                      </div>
                    ))}
                  </div>

                  <div className="mt-4 rounded-xl bg-primary py-2.5 text-center text-xs font-bold text-white">
                    دریافت پیشنهاد قیمت
                  </div>
                </div>
              </div>
            </div>

            <div className="flex flex-col items-center gap-3 rounded-2xl border border-white/10 bg-white/5 p-4 md:p-6 shadow-2xl shadow-black/30 w-full max-w-[340px] mx-auto">
              <p className="text-xs md:text-sm font-bold text-white text-center">
                اسکن کنید برای دانلود اپلیکیشن
              </p>
              <a href="/downloads/partshop.apk" className="block">
                <img
                  src={`https://api.qrserver.com/v1/create-qr-code/?size=400x400&data=${encodeURIComponent("https://partshops.ir/downloads/partshop.apk")}`}
                  alt="QR Code دانلود"
                  className="w-40 h-40 md:w-64 md:h-64 rounded-xl bg-white shadow-xl"
                />
              </a>
              <p className="text-[9px] md:text-sm text-zinc-400 text-center font-medium">
                partshops.ir/downloads/partshop.apk
              </p>
            </div>
          </div>
        </div>
      </section>

      <section className="max-w-7xl mx-auto px-4 pb-12">
        <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
          {[
            { icon: ClipboardList, title: "ثبت درخواست", text: "قطعه و مشخصات خودرو را وارد کنید." },
            { icon: Send, title: "دریافت پیشنهاد", text: "فروشندگان مرتبط قیمت پیشنهاد می‌دهند." },
            { icon: ShieldCheck, title: "انتخاب مطمئن", text: "فروشنده تاییدشده را انتخاب کنید." },
            { icon: Truck, title: "ارسال و تحویل", text: "سفارش را پیگیری و تحویل بگیرید." },
          ].map((step, index) => (
            <div key={step.title} className="rounded-2xl border border-border bg-surface p-4">
              <div className="flex items-center justify-between">
                <div className="w-10 h-10 rounded-xl bg-primary/10 text-primary flex items-center justify-center">
                  <step.icon className="w-5 h-5" />
                </div>
                <span className="text-2xl font-black text-border">{new Intl.NumberFormat("fa-IR").format(index + 1)}</span>
              </div>
              <p className="mt-3 text-sm font-bold">{step.title}</p>
              <p className="mt-1 text-xs text-muted leading-relaxed">{step.text}</p>
            </div>
          ))}
        </div>
      </section>

      <section className="max-w-7xl mx-auto px-4 pb-12">
        <div className="flex items-end justify-between gap-4 mb-5">
          <div>
            <h2 className="text-xl font-black">دسته‌بندی قطعات</h2>
            <p className="text-xs text-muted mt-1">دسته مورد نظر خود را انتخاب کنید و درخواست ثبت کنید.</p>
          </div>
          <Link href="/request/new" className="text-xs font-bold text-primary hover:text-primary-hover whitespace-nowrap">
            همه دسته‌ها
          </Link>
        </div>
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-3">
          {categories.map((category) => (
            <Link
              key={category.id}
              href={`/request/new?category=${category.slug}`}
              className="group rounded-2xl border border-border bg-surface p-4 hover:border-primary/40 hover:bg-surface-hover transition-colors"
            >
              <div className="flex items-center justify-between">
                <span className="text-2xl">{category.icon ?? "🔧"}</span>
                <ArrowLeft className="w-4 h-4 text-muted group-hover:text-primary transition-colors" />
              </div>
              <p className="mt-3 text-sm font-bold">{category.name}</p>
              <p className="mt-1 text-[11px] text-muted">
                {category.children?.length
                  ? `${new Intl.NumberFormat("fa-IR").format(category.children.length)} زیردسته`
                  : `${new Intl.NumberFormat("fa-IR").format(category.sellerCount ?? 0)} فروشنده`}
              </p>
            </Link>
          ))}
        </div>
      </section>

      {recentRequests.length > 0 && (
        <section className="max-w-7xl mx-auto px-4 pb-14">
          <div className="flex items-end justify-between gap-4 mb-5">
            <div>
              <h2 className="text-xl font-black">آخرین درخواست‌های شما</h2>
              <p className="text-xs text-muted mt-1">وضعیت و پیشنهادهای دریافتی را ببینید.</p>
            </div>
            <Link href="/account/requests" className="text-xs font-bold text-primary hover:text-primary-hover whitespace-nowrap">
              مشاهده همه
            </Link>
          </div>
          <div className="space-y-2">
            {recentRequests.map((request) => (
              <Link
                key={request.id}
                href={`/account/requests/${request.id}`}
                className="flex flex-col sm:flex-row sm:items-center gap-3 rounded-2xl border border-border bg-surface p-4 hover:bg-surface-hover transition-colors"
              >
                <div className="min-w-0 flex-1">
                  <p className="text-sm font-bold truncate">
                    {request.items.map((item) => item.title).join("، ")}
                  </p>
                  <p className="text-[11px] text-muted mt-1">
                    {request.city ?? "—"} · {formatDate(request.createdAt)}
                  </p>
                </div>
                <div className="flex items-center gap-3 shrink-0">
                  {request.status === "OPEN" && <Countdown expiresAt={request.expiresAt} />}
                  <span className={`rounded-full px-2.5 py-1 text-[10px] font-bold ${REQUEST_STATUS_CLASSES[request.status]}`}>
                    {REQUEST_STATUS_LABELS[request.status]}
                  </span>
                  <span className="text-[11px] text-muted inline-flex items-center gap-1">
                    <Users className="w-3.5 h-3.5" />
                    {new Intl.NumberFormat("fa-IR").format(request.offerCount)} پیشنهاد
                  </span>
                </div>
              </Link>
            ))}
          </div>
        </section>
      )}

      <section className="border-t border-border bg-surface/50">
        <div className="max-w-7xl mx-auto px-4 py-12 grid grid-cols-1 md:grid-cols-3 gap-4">
          {[
            { icon: Clock, title: "پاسخ سریع", text: "درخواست شما ۳۰ دقیقه فعال می‌ماند تا فروشندگان فرصت قیمت‌دهی داشته باشند." },
            { icon: ShieldCheck, title: "فروشنده تاییدشده", text: "فقط فروشندگان احراز هویت‌شده به درخواست‌های مرتبط دسترسی دارند." },
            { icon: BadgeCheck, title: "انتخاب با شماست", text: "همه پیشنهادها را مقایسه کنید و بهترین قیمت و شرایط را انتخاب کنید." },
          ].map((item) => (
            <div key={item.title} className="rounded-2xl border border-border bg-surface p-5">
              <item.icon className="w-5 h-5 text-primary" />
              <p className="mt-3 text-sm font-bold">{item.title}</p>
              <p className="mt-1 text-xs text-muted leading-relaxed">{item.text}</p>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
