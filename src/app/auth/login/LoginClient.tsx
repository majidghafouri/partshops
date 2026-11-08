"use client";

import { useState } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { Mail, Phone, Lock, Eye, EyeOff, ArrowLeft, Loader2, MessageSquare, CheckCircle2, Sparkles } from "lucide-react";
import GoogleButton from "@/components/GoogleButton";

const GOOGLE_ERRORS: Record<string, string> = {
  google_failed: "ورود با گوگل ناموفق بود. دوباره تلاش کنید.",
  google_not_configured: "ورود با گوگل هنوز پیکربندی نشده است.",
  google_email_taken: "این ایمیل قبلاً با روش دیگری ثبت شده است. با رمز عبور وارد شوید.",
};

export default function LoginClient() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const nextUrl = searchParams.get("next") || null;
  const googleError = searchParams.get("error");
  const [mode, setMode] = useState<"password" | "otp">("password");
  const [method, setMethod] = useState<"email" | "phone">("phone");
  const [showPassword, setShowPassword] = useState(false);
  const [identifier, setIdentifier] = useState("");
  const [password, setPassword] = useState("");
  const [otpPhone, setOtpPhone] = useState("");
  const [otpCode, setOtpCode] = useState("");
  const [otpSent, setOtpSent] = useState(false);
  const [countdown, setCountdown] = useState(0);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [info, setInfo] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const fieldError = (key: string) => fieldErrors[key];
  const fieldClass = (key: string, base: string) =>
    `${base} ${fieldError(key) ? "border-danger focus:border-danger focus:ring-danger" : ""}`;

  function redirectHome(role?: string) {
    if (nextUrl) {
      router.push(nextUrl);
    } else {
      router.push(
        role === "ADMIN" ? "/admin" : role === "SELLER" ? "/seller/dashboard" : "/account/requests"
      );
    }
    router.refresh();
  }

  function startCountdown(seconds: number) {
    setCountdown(seconds);
    const timer = setInterval(() => {
      setCountdown((c) => {
        if (c <= 1) clearInterval(timer);
        return c - 1;
      });
    }, 1000);
  }

  async function handlePasswordLogin(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    setInfo(null);
    setFieldErrors({});
    setSaving(true);
    try {
      const res = await fetch("/api/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ identifier, password }),
      });
      const data = await res.json();
      if (!res.ok) {
        if (data.field) setFieldErrors({ [data.field]: data.error });
        setError(data.error || "خطا در ورود");
        return;
      }
      redirectHome(data.user?.role);
    } catch {
      setError("خطا در برقراری ارتباط با سرور");
    } finally {
      setSaving(false);
    }
  }

  async function handleOtpRequest() {
    setError(null);
    setInfo(null);
    setFieldErrors({});
    setSaving(true);
    try {
      const res = await fetch("/api/auth/otp/request", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ phone: otpPhone }),
      });
      const data = await res.json();
      if (!res.ok) {
        if (data.field) setFieldErrors({ [data.field]: data.error });
        setError(data.error || "خطا در ارسال کد");
        return;
      }
      setOtpSent(true);
      startCountdown(60);
      setInfo(data.devCode ? `کد ارسال شده (توسعه): ${data.devCode}` : "کد یکبار مصرف ارسال شد");
    } catch {
      setError("خطا در برقراری ارتباط با سرور");
    } finally {
      setSaving(false);
    }
  }

  async function handleOtpVerify(e: React.FormEvent) {
    e.preventDefault();
    setError(null);
    setInfo(null);
    setFieldErrors({});
    setSaving(true);
    try {
      const res = await fetch("/api/auth/otp/verify", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ phone: otpPhone, code: otpCode }),
      });
      const data = await res.json();
      if (!res.ok) {
        if (data.field) setFieldErrors({ [data.field]: data.error });
        setError(data.error || "خطا در تایید کد");
        return;
      }
      redirectHome(data.user?.role);
    } catch {
      setError("خطا در برقراری ارتباط با سرور");
    } finally {
      setSaving(false);
    }
  }

  const inputClass =
    "w-full h-12 pr-12 pl-4 rounded-xl bg-background/60 border border-border/80 text-foreground placeholder:text-muted text-sm focus:outline-none focus:border-primary focus:ring-2 focus:ring-primary/30 transition-all backdrop-blur-sm";

  return (
    <div className="min-h-screen relative overflow-hidden flex">
      <div className="absolute inset-0 bg-[radial-gradient(ellipse_at_top_left,rgba(249,115,22,0.18),transparent_50%),radial-gradient(ellipse_at_bottom_right,rgba(59,130,246,0.12),transparent_50%)]" />
      <div className="absolute top-1/4 -left-32 w-96 h-96 bg-primary/20 rounded-full blur-3xl animate-pulse" />
      <div className="absolute bottom-1/4 -right-32 w-96 h-96 bg-accent/20 rounded-full blur-3xl animate-pulse" style={{ animationDelay: "1s" }} />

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
            خوش آمدید به
            <br />
            <span className="text-primary">پارت شاپ</span>
          </h2>
          <p className="text-sm text-white/70 leading-relaxed max-w-md">
            حساب کاربری خود را باز کنید تا درخواست‌ها، پیشنهادها و سفارش‌های خود را مدیریت کنید.
          </p>
          <ul className="space-y-3 text-sm">
            {[
              "ورود سریع با موبایل یا ایمیل",
              "ورود با کد یکبار مصرف",
              "ورود با حساب گوگل",
              "دسترسی به پنل فروشندگی",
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

      <main className="relative z-10 w-full lg:w-1/2 flex items-center justify-center px-4 py-8 lg:py-0">
        <div className="w-full max-w-md">
          <div className="lg:hidden text-center mb-6">
            <div className="w-14 h-14 mx-auto rounded-2xl bg-primary flex items-center justify-center text-white font-black text-2xl shadow-lg shadow-primary/30 mb-3">
              پ
            </div>
            <h1 className="text-xl font-black">پارت شاپ</h1>
            <p className="text-xs text-muted mt-1">ورود به حساب</p>
          </div>

          <div className="bg-surface/80 backdrop-blur-xl rounded-3xl border border-border/60 shadow-2xl p-6 sm:p-8">
            <div className="mb-6">
              <div className="inline-flex items-center gap-2 rounded-full bg-primary/10 px-3 py-1 text-[11px] text-primary font-bold mb-3">
                <Sparkles className="w-3.5 h-3.5" />
                خوش آمدید
              </div>
              <h1 className="text-2xl font-black">ورود</h1>
              <p className="text-sm text-muted mt-1">حساب کاربری خود را باز کنید</p>
            </div>

            {(error || googleError) && (
              <div className="bg-danger/10 border border-danger/30 text-danger rounded-xl px-4 py-3 text-sm mb-4 animate-fade-in">
                {error ?? (googleError ? GOOGLE_ERRORS[googleError] ?? "خطا در ورود با گوگل" : "")}
              </div>
            )}
            {info && (
              <div className="bg-primary/10 border border-primary/30 text-primary rounded-xl px-4 py-3 text-sm mb-4" dir="ltr">
                {info}
              </div>
            )}

            {/* Mode tabs */}
            <div className="flex bg-surface-hover rounded-xl p-1 mb-4">
              <button
                onClick={() => { setMode("password"); setError(null); setInfo(null); }}
                className={`flex-1 flex items-center justify-center gap-2 py-2.5 rounded-lg text-xs font-medium transition-colors ${
                  mode === "password" ? "bg-primary text-white" : "text-muted hover:text-foreground"
                }`}
              >
                <Lock className="w-3.5 h-3.5" />
                رمز عبور
              </button>
              <button
                onClick={() => { setMode("otp"); setError(null); setInfo(null); }}
                className={`flex-1 flex items-center justify-center gap-2 py-2.5 rounded-lg text-xs font-medium transition-colors ${
                  mode === "otp" ? "bg-primary text-white" : "text-muted hover:text-foreground"
                }`}
              >
                <MessageSquare className="w-3.5 h-3.5" />
                کد یکبار مصرف
              </button>
            </div>

            {mode === "password" ? (
              <>
                <div className="flex bg-surface-hover rounded-xl p-1 mb-4">
                  <button
                    onClick={() => setMethod("phone")}
                    className={`flex-1 flex items-center justify-center gap-2 py-2 rounded-lg text-xs font-medium transition-colors ${
                      method === "phone" ? "bg-surface text-foreground shadow-sm" : "text-muted hover:text-foreground"
                    }`}
                  >
                    <Phone className="w-3.5 h-3.5" />
                    موبایل
                  </button>
                  <button
                    onClick={() => setMethod("email")}
                    className={`flex-1 flex items-center justify-center gap-2 py-2 rounded-lg text-xs font-medium transition-colors ${
                      method === "email" ? "bg-surface text-foreground shadow-sm" : "text-muted hover:text-foreground"
                    }`}
                  >
                    <Mail className="w-3.5 h-3.5" />
                    ایمیل
                  </button>
                </div>

                <form onSubmit={handlePasswordLogin} noValidate className="space-y-4">
                  <div>
                    <label className="block text-xs font-medium text-muted-foreground mb-2">
                      {method === "phone" ? "شماره موبایل" : "آدرس ایمیل"}
                    </label>
                    <div className="relative">
                      <input
                        type={method === "phone" ? "tel" : "email"}
                        value={identifier}
                        onChange={(e) => setIdentifier(e.target.value)}
                        placeholder={method === "phone" ? "۰۹۱۲۱۲۳۴۵۶۷" : "example@email.com"}
                        className={fieldClass(
                          "identifier",
                          inputClass
                        )}
                        dir={method === "phone" ? "ltr" : "rtl"}
                      />
                      <span className="absolute right-4 top-1/2 -translate-y-1/2">
                        {method === "phone" ? <Phone className="w-4 h-4 text-muted" /> : <Mail className="w-4 h-4 text-muted" />}
                      </span>
                    </div>
                    {fieldError("identifier") && <p className="mt-1 text-[11px] text-danger">{fieldError("identifier")}</p>}
                  </div>

                  <div>
                    <label className="block text-xs font-medium text-muted-foreground mb-2">رمز عبور</label>
                    <div className="relative">
                      <input
                        type={showPassword ? "text" : "password"}
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        placeholder="رمز عبور خود را وارد کنید"
                        className={fieldClass(
                          "password",
                          inputClass
                        )}
                      />
                      <span className="absolute right-4 top-1/2 -translate-y-1/2">
                        <Lock className="w-4 h-4 text-muted" />
                      </span>
                      <button
                        type="button"
                        onClick={() => setShowPassword(!showPassword)}
                        className="absolute left-4 top-1/2 -translate-y-1/2 text-muted hover:text-foreground"
                      >
                        {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                      </button>
                    </div>
                    {fieldError("password") && <p className="mt-1 text-[11px] text-danger">{fieldError("password")}</p>}
                  </div>

                  <button
                    type="submit"
                    disabled={saving}
                    className="w-full h-12 bg-gradient-to-r from-primary to-primary-dark hover:opacity-90 disabled:opacity-60 text-white rounded-xl font-bold text-sm transition-all flex items-center justify-center gap-2 shadow-lg shadow-primary/25"
                  >
                    {saving && <Loader2 className="w-4 h-4 animate-spin" />}
                    ورود
                    {!saving && <ArrowLeft className="w-4 h-4" />}
                  </button>
                </form>
              </>
            ) : (
              <>
                <div className="space-y-4">
                  <div>
                    <label className="block text-xs font-medium text-muted-foreground mb-2">شماره موبایل</label>
                    <div className="relative">
                      <input
                        type="tel"
                        value={otpPhone}
                        onChange={(e) => setOtpPhone(e.target.value)}
                        placeholder="۰۹۱۲۱۲۳۴۵۶۷"
                        className={fieldClass("phone", inputClass)}
                        dir="ltr"
                        disabled={otpSent}
                      />
                      <span className="absolute right-4 top-1/2 -translate-y-1/2">
                        <Phone className="w-4 h-4 text-muted" />
                      </span>
                    </div>
                    {fieldError("phone") && <p className="mt-1 text-[11px] text-danger">{fieldError("phone")}</p>}
                  </div>

                  {!otpSent ? (
                    <button
                      type="button"
                      onClick={handleOtpRequest}
                      disabled={saving}
                      className="w-full h-12 bg-gradient-to-r from-primary to-primary-dark hover:opacity-90 disabled:opacity-60 text-white rounded-xl font-bold text-sm transition-all flex items-center justify-center gap-2 shadow-lg shadow-primary/25"
                    >
                      {saving && <Loader2 className="w-4 h-4 animate-spin" />}
                      ارسال کد
                      {!saving && <ArrowLeft className="w-4 h-4" />}
                    </button>
                  ) : (
                    <>
                      <div>
                        <label className="block text-xs font-medium text-muted-foreground mb-2">کد یکبار مصرف</label>
                        <input
                          type="text"
                          inputMode="numeric"
                          value={otpCode}
                          onChange={(e) => setOtpCode(e.target.value)}
                          placeholder="۱۲۳۴۵۶"
                          className={fieldClass("code", inputClass)}
                          dir="ltr"
                        />
                      </div>
                      <button
                        type="button"
                        onClick={handleOtpVerify}
                        disabled={saving}
                        className="w-full h-12 bg-gradient-to-r from-primary to-primary-dark hover:opacity-90 disabled:opacity-60 text-white rounded-xl font-bold text-sm transition-all flex items-center justify-center gap-2 shadow-lg shadow-primary/25"
                      >
                        {saving && <Loader2 className="w-4 h-4 animate-spin" />}
                        تایید و ورود
                        {!saving && <ArrowLeft className="w-4 h-4" />}
                      </button>
                      <div className="flex items-center justify-between text-xs">
                        <button
                          type="button"
                          onClick={() => { setOtpSent(false); setOtpCode(""); }}
                          className="text-muted hover:text-foreground"
                        >
                          تغییر شماره
                        </button>
                        {countdown > 0 ? (
                          <span className="text-muted">ارسال مجدد در {countdown} ثانیه</span>
                        ) : (
                          <button
                            type="button"
                            onClick={handleOtpRequest}
                            disabled={saving}
                            className="text-primary hover:text-primary-hover font-medium"
                          >
                            ارسال مجدد کد
                          </button>
                        )}
                      </div>
                    </>
                  )}
                </div>
              </>
            )}

            <div className="flex items-center gap-3 my-6">
              <div className="flex-1 h-px bg-border" />
              <span className="text-xs text-muted">یا</span>
              <div className="flex-1 h-px bg-border" />
            </div>
            <GoogleButton />

            <p className="text-center text-sm text-muted mt-6">
              حساب کاربری ندارید؟{" "}
              <Link href="/auth/register" className="text-primary hover:text-primary-hover font-medium transition-colors">
                ثبت‌نام کنید
              </Link>
            </p>
          </div>
        </div>
      </main>
    </div>
  );
}