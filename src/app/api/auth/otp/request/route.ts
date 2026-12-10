import { NextRequest, NextResponse } from "next/server";
import { z } from "zod";
import { validationError } from "@/lib/validation";
import { prisma } from "@/lib/prisma";
import { generateOtpCode } from "@/lib/auth";
import { isEmailConfigured, sendOtpEmail } from "@/lib/email";
import { clientIp, rateLimit, rateLimitedMessage } from "@/lib/rate-limit";

const requestSchema = z.object({
  email: z.string().email("ایمیل نامعتبر است"),
});

const OTP_TTL_MINUTES = 5;
const RESEND_COOLDOWN_SECONDS = 60;

export async function POST(request: NextRequest) {
  const ipLimit = rateLimit(`otp-request:ip:${clientIp(request)}`, 20, 60 * 60 * 1000);
  if (!ipLimit.allowed) {
    return NextResponse.json(rateLimitedMessage(ipLimit), {
      status: 429,
      headers: { "Retry-After": String(ipLimit.retryAfterSeconds) },
    });
  }

  try {
    const body = await request.json();
    const parsed = requestSchema.safeParse(body);

    if (!parsed.success) {
      return NextResponse.json(validationError(parsed.error), { status: 400 });
    }

    const email = parsed.data.email.trim().toLowerCase();

    const recent = await prisma.otpCode.findFirst({
      where: {
        email,
        createdAt: { gte: new Date(Date.now() - RESEND_COOLDOWN_SECONDS * 1000) },
      },
      orderBy: { createdAt: "desc" },
    });
    if (recent) {
      return NextResponse.json(
        { error: "برای درخواست کد جدید کمی صبر کنید", field: "email" },
        { status: 429 }
      );
    }

    const user = await prisma.user.findUnique({ where: { email } });
    if (!user) {
      return NextResponse.json(
        { error: "کاربری با این ایمیل یافت نشد. ابتدا ثبت‌نام کنید.", field: "email" },
        { status: 404 }
      );
    }

    const emailConfigured = isEmailConfigured();
    if (!emailConfigured && process.env.NODE_ENV === "production") {
      return NextResponse.json(
        { error: "سرویس ایمیل هنوز پیکربندی نشده است", field: "email" },
        { status: 503 }
      );
    }

    const code = generateOtpCode();
    const otp = await prisma.otpCode.create({
      data: {
        email,
        code,
        expiresAt: new Date(Date.now() + OTP_TTL_MINUTES * 60 * 1000),
      },
    });

    if (emailConfigured) {
      try {
        await sendOtpEmail(email, code);
      } catch {
        await prisma.otpCode.delete({ where: { id: otp.id } });
        return NextResponse.json(
          { error: "ارسال ایمیل انجام نشد؛ دوباره تلاش کنید", field: "email" },
          { status: 502 }
        );
      }
    }

    return NextResponse.json({
      message: "کد یکبار مصرف به ایمیل شما ارسال شد",
      devCode: process.env.NODE_ENV === "production" ? undefined : code,
    });
  } catch (error) {
    console.error("OTP request error:", error);
    return NextResponse.json({ error: "خطای داخلی سرور" }, { status: 500 });
  }
}
