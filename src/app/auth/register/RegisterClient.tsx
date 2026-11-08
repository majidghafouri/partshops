"use client";

import { useState } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { Mail, Phone, Lock, User, Eye, EyeOff, ArrowLeft, Loader2, ClipboardList, Store, CheckCircle2, Sparkles } from "lucide-react";
import GoogleButton from "@/components/GoogleButton";

export default function RegisterClient() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const [method, setMethod] = useState<"phone" | "email">("phone");
  const [role, setRole] = useState<"customer" | "seller">(
    searchParams.get("role") === "seller" ? "seller" : "customer"
  );
  const [showPassword, setShowPassword] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [acceptedTerms, setAcceptedTerms] = useState(false);
  const fieldError = (key: string) => fieldErrors[key];
  const fieldClass = (key: string, base: string) =>
    `${base} ${fieldError(key) ? "border-danger focus:border-danger focus:ring-danger" : ""}`;
  const identifierField = method === "phone" ? "phone" : "email";
  const [form, setForm] = useState({
    name: "",
    identifier: "",
    password: "",
    confirmPassword: "",
  });

  const isSeller = role === "seller";

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    setError(null);
    setFieldErrors({});

    const errors: Record<string, string> = {};
    if (!form.name.trim()) errors.name = "نام و نام خانوادگی را وارد کنید";
    if (!form.identifier.trim()) errors[identifierField] = method === "phone" ? "شماره موبایل را وارد کنید" : "آدرس ایمیل را وارد کنید";
    if (form.password.length < 8) errors.password = "رمز عبور باید حداقل ۸ کاراکتر باشد";
    if (form.password !== form.confirmPassword) errors.confirmPassword = "رمز عبور و تکرار آن یکسان نیست";
    if (!acceptedTerms) errors.terms = "پذیرش شرایط استفاده الزامی است";

    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      setError("لطفاً خطاهای مشخص‌شده را اصلاح کنید");
      return;
    }

    setSaving(true);
    try {
      const res = await fetch("/api/auth/register", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          name: form.name,
          email: method === "email" ? form.identifier.trim() : undefined,
          phone: method === "phone" ? form.identifier.trim() : undefined,
          password: form.password,
          role: isSeller ? "SELLER" : "CUSTOMER",
        }),
      });
      const data = await res.json();
      if (!res.ok) {
        if (data.field) setFieldErrors({ [data.field]: data.error });
        setError(data.error || "خطا در ثبت‌نام");
        return;
      }
      router.push(isSeller ? "/seller/profile" : "/account/requests");
      router.refresh();
    } catch {
      setError("خطا در برقراری ارتباط با سرور");
    } finally {
      setSaving(false);
    }
  }

  const inputClass =
    "w-full h-12 pr-12 pl-4 rounded-xl bg-background/60 border border-border/80 text-foreground placeholder:text-muted text-sm focus:outline-none focus:border-primary focus:ring-2 focus:ring-primary/30 transition-all backdrop-blur-sm";

  const roleOptions = [
    { value: "customer", label: "مشتری", icon: ClipboardList, desc: "ثبت درخواست قطعه مورد نیازم" },
    { value: "seller", label: "فروشنده", icon: Store, desc: "فروش قطعه‌های یدکی مورد نیاز" },
  ];

  return (
    <div className="min-h-screen relative overflow-hidden flex">
      {/* Animated background */}
      <div className="absolute inset-0 bg-[radial-gradient(ellipse_at_top_left,rgba(249,115,22,0.18),transparent_50%),radial-gradient(ellipse_at_bottom_right,rgba(59,130,246,0.12),transparent_50%)]" />
      <div className="absolute top-1/4 -left-32 w-96 h-96 bg-primary/20 rounded-full blur-3xl animate-pulse" />
      <div className="absolute bottom-1/4 -right-32 w-96 h-96 bg-accent/20 rounded-full blur-3xl animate-pulse" style={{ animationDelay: "1s" }} />

      {/* Left branding panel */}
      <aside className="hidden lg:flex lg:w-1/2 relative flex-col justify-between p-12 text-white">
        <div className="relative z-10">
          <div className="flex items-center gap-3">
            <div className="w-12 h-12 rounded-2xl bg-primary flex items-center justify-center font-black text-2xl shadow-lg shadow-primary/30">
              پ
            </div>
            <div>
              <p className="text-xl font-black">پارت شاپ</p>
              <p className="text-xs text-white/60">بازار درخواست قطعات یدکی</p>
            </div>
          </div>
        </div>

        <div className="relative z-10 space-y-6">
          <h2 className="text-4xl font-black leading-tight">
            قطعه مورد نیازت رو بگو،
            <br />
            <span className="text-primary">فروشنده‌ها قیمت می‌دن</span>
          </h2>
          <p className="text-sm text-white/70 leading-relaxed max-w-md">
            درخواست قطعه را ثبت کنید تا در کمتر از ۳۰ دقیقه از فروشندگان معتبر و تاییدشده، پیشنهاد قیمت دریافت کنید.
          </p>
          <ul className="space-y-3 text-sm">
            {[
              "ثبت درخواست در کمتر از یک دقیقه",
              "پیشنهاد قیمت از فروشندگان تاییدشده",
              "مقایسه و انتخاب بهترین پیشنهاد",
              "پیگیری و تحویل سفارش",
            ].map((item) => (
              <li key={item} className="flex items-center gap-2 text-white/80">
                <CheckCircle2 className="w-4 h-4 text-primary shrink-0" />
                {item}
              </li>
            ))}
          </ul>
        </div>

        <div className="relative z-10 text-xs text-white/40">
          © {new Date().getFullYear()} پارت شاپ — partshops.ir
        </div>
      </aside>

      {/* Right form panel */}
      <main className="relative z-10 w-full lg:w-1/2 flex items-center justify-center px-4 py-8 lg:py-0">
        <div className="w-full max-w-md">
          {/* Mobile brand */}
          <div className="lg:hidden text-center mb-6">
            <div className="w-14 h-14 mx-auto rounded-2xl bg-primary flex items-center justify-center text-white font-black text-2xl shadow-lg shadow-primary/30 mb-3">
              پ
            </div>
            <h1 className="text-xl font-black">پارت شاپ</h1>
            <p className="text-xs text-muted mt-1">ثبت‌نام در پلتفرم</p>
          </div>

          <div className="bg-surface/80 backdrop-blur-xl rounded-3xl border border-border/60 shadow-2xl p-6 sm:p-8">
            <div className="mb-6">
              <div className="inline-flex items-center gap-2 rounded-full bg-primary/10 px-3 py-1 text-[11px] text-primary font-bold mb-3">
                <Sparkles className="w-3.5 h-3.5" />
                شروع رایگان
              </div>
              <h1 className="text-2xl font-black">ثبت‌نام</h1>
              <p className="text-sm text-muted mt-1">حساب کاربری جدید بسازید</p>
            </div>

            {error && (
              <div className="bg-danger/10 border border-danger/30 text-danger rounded-xl px-4 py-3 text-sm mb-4 animate-fade-in">
                {error}
              </div>
            )}

            <form onSubmit={handleSubmit} noValidate className="space-y-4">
              {/* Role selector */}
              <div className="grid grid-cols-2 gap-2 p-1 bg-surface-hover rounded-xl">
                {roleOptions.map((option) => (
                  <button
                    key={option.value}
                    type="button"
                    onClick={() => setRole(option.value as "customer" | "seller")}
                    className={`flex items-center justify-center gap-2 py-2.5 rounded-lg text-xs font-bold transition-all ${
                      role === option.value
                        ? "bg-primary text-white shadow-md"
                        : "text-muted hover:text-foreground"
                    }`}
                  >
                    <option.icon className="w-4 h-4" />
                    {option.label}
                  </button>
                ))}
              </div>

              {/* Method tabs */}
              <div className="flex bg-surface-hover rounded-xl p-1">
                <button
                  type="button"
                  onClick={() => setMethod("phone")}
                  className={`flex-1 flex items-center justify-center gap-2 py-2 rounded-lg text-xs font-medium transition-colors ${
                    method === "phone" ? "bg-surface text-foreground shadow-sm" : "text-muted hover:text-foreground"
                  }`}
                >
                  <Phone className="w-3.5 h-3.5" />
                  موبایل
                </button>
                <button
                  type="button"
                  onClick={() => setMethod("email")}
                  className={`flex-1 flex items-center justify-center gap-2 py-2 rounded-lg text-xs font-medium transition-colors ${
                    method === "email" ? "bg-surface text-foreground shadow-sm" : "text-muted hover:text-foreground"
                  }`}
                >
                  <Mail className="w-3.5 h-3.5" />
                  ایمیل
                </button>
              </div>

              <div>
                <label className="block text-xs font-medium text-muted-foreground mb-2">نام و نام خانوادگی *</label>
                <div className="relative">
                  <input
                    value={form.name}
                    onChange={(event) => setForm({ ...form, name: event.target.value })}
                    placeholder="نام خود را وارد کنید"
                    className={fieldClass("name", inputClass)}
                  />
                  <User className="absolute right-4 top-1/2 -translate-y-1/2 w-4 h-4 text-muted" />
                </div>
                {fieldError("name") && <p className="mt-1 text-[11px] text-danger">{fieldError("name")}</p>}
              </div>

              <div>
                <label className="block text-xs font-medium text-muted-foreground mb-2">
                  {method === "phone" ? "شماره موبایل *" : "آدرس ایمیل *"}
                </label>
                <div className="relative">
                  <input
                    type={method === "phone" ? "tel" : "email"}
                    value={form.identifier}
                    onChange={(event) => setForm({ ...form, identifier: event.target.value })}
                    placeholder={method === "phone" ? "۰۹۱۲۱۲۳۴۵۶۷" : "example@email.com"}
                    className={fieldClass(identifierField, inputClass)}
                    dir={method === "phone" ? "ltr" : "rtl"}
                  />
                  <span className="absolute right-4 top-1/2 -translate-y-1/2">
                    {method === "phone" ? <Phone className="w-4 h-4 text-muted" /> : <Mail className="w-4 h-4 text-muted" />}
                  </span>
                </div>
                {fieldError(identifierField) && <p className="mt-1 text-[11px] text-danger">{fieldError(identifierField)}</p>}
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-medium text-muted-foreground mb-2">رمز عبور *</label>
                  <div className="relative">
                    <input
                      type={showPassword ? "text" : "password"}
                      value={form.password}
                      onChange={(event) => setForm({ ...form, password: event.target.value })}
                      placeholder="حداقل ۸ کاراکتر"
                      className={fieldClass(
                        "password",
                        "w-full h-12 pr-12 pl-12 rounded-xl bg-background/60 border border-border/80 text-foreground placeholder:text-muted text-sm focus:outline-none focus:border-primary focus:ring-2 focus:ring-primary/30 transition-all backdrop-blur-sm"
                      )}
                    />
                    <Lock className="absolute right-4 top-1/2 -translate-y-1/2 w-4 h-4 text-muted" />
                    <button
                      type="button"
                      onClick={() => setShowPassword((value) => !value)}
                      className="absolute left-4 top-1/2 -translate-y-1/2 text-muted hover:text-foreground"
                    >
                      {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                    </button>
                  </div>
                  {fieldError("password") && <p className="mt-1 text-[11px] text-danger">{fieldError("password")}</p>}
                </div>
                <div>
                  <label className="block text-xs font-medium text-muted-foreground mb-2">تکرار رمز عبور *</label>
                  <div className="relative">
                    <input
                      type="password"
                      value={form.confirmPassword}
                      onChange={(event) => setForm({ ...form, confirmPassword: event.target.value })}
                      placeholder="رمز عبور را مجدداً وارد کنید"
                      className={fieldClass(
                        "confirmPassword",
                        "w-full h-12 pr-12 pl-4 rounded-xl bg-background/60 border border-border/80 text-foreground placeholder:text-muted text-sm focus:outline-none focus:border-primary focus:ring-2 focus:ring-primary/30 transition-all backdrop-blur-sm"
                      )}
                    />
                    <Lock className="absolute right-4 top-1/2 -translate-y-1/2 w-4 h-4 text-muted" />
                  </div>
                  {fieldError("confirmPassword") && <p className="mt-1 text-[11px] text-danger">{fieldError("confirmPassword")}</p>}
                </div>
              </div>

              <label className="flex items-start gap-2 cursor-pointer">
                <input
                  type="checkbox"
                  checked={acceptedTerms}
                  onChange={(event) => setAcceptedTerms(event.target.checked)}
                  className="w-4 h-4 mt-0.5 rounded border-border accent-primary"
                />
                <span className="text-xs text-muted-foreground leading-relaxed">
                  با <span className="text-primary">شرایط استفاده</span> و{" "}
                  <span className="text-primary">حریم خصوصی</span> موافقم
                </span>
              </label>
              {fieldError("terms") && <p className="mt-1 text-[11px] text-danger">{fieldError("terms")}</p>}

              {isSeller && (
                <div className="rounded-xl border border-primary/20 bg-primary/5 px-4 py-3 text-[11px] text-muted-foreground leading-relaxed">
                  پس از ثبت‌نام، اطلاعات فروشگاه، دسته‌بندی‌ها و آدرس را در چند مرحله ساده تکمیل می‌کنید.
                </div>
              )}

              <button
                type="submit"
                disabled={saving}
                className="w-full h-12 bg-gradient-to-r from-primary to-primary-dark hover:opacity-90 disabled:opacity-60 text-white rounded-xl font-bold text-sm transition-all flex items-center justify-center gap-2 shadow-lg shadow-primary/25"
              >
                {saving && <Loader2 className="w-4 h-4 animate-spin" />}
                {isSeller ? "ثبت‌نام و ادامه" : "ثبت‌نام"}
                {!saving && <ArrowLeft className="w-4 h-4" />}
              </button>
            </form>

            <div className="flex items-center gap-3 my-6">
              <div className="flex-1 h-px bg-border" />
              <span className="text-xs text-muted">یا</span>
              <div className="flex-1 h-px bg-border" />
            </div>
            <GoogleButton />

            <p className="text-center text-sm text-muted mt-6">
              قبلاً ثبت‌نام کرده‌اید؟{" "}
              <Link href="/auth/login" className="text-primary hover:text-primary-hover font-medium transition-colors">
                وارد شوید
              </Link>
            </p>
          </div>
        </div>
      </main>
    </div>
  );
}