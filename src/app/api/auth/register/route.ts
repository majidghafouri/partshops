import { NextRequest, NextResponse } from "next/server";
import { z } from "zod";
import { validationError } from "@/lib/validation";
import { prisma } from "@/lib/prisma";
import { hashPassword, createSession } from "@/lib/auth";
import { clientIp, rateLimit, rateLimitedMessage } from "@/lib/rate-limit";

const registerSchema = z.object({
  name: z.string().min(2, "نام الزامی است"),
  email: z.string().email("ایمیل نامعتبر است"),
  password: z.string().min(8, "رمز عبور باید حداقل ۸ کاراکتر باشد"),
  role: z.enum(["CUSTOMER", "SELLER"]).default("CUSTOMER"),
  city: z.string().optional(),
});

export async function POST(request: NextRequest) {
  const ip = clientIp(request);
  const ipLimit = rateLimit(`register:ip:${ip}`, 10, 60 * 60 * 1000);
  if (!ipLimit.allowed) {
    return NextResponse.json(rateLimitedMessage(ipLimit), {
      status: 429,
      headers: { "Retry-After": String(ipLimit.retryAfterSeconds) },
    });
  }

  try {
    const body = await request.json();
    const parsed = registerSchema.safeParse(body);
    if (!parsed.success) {
      return NextResponse.json(validationError(parsed.error), { status: 400 });
    }

    const { name, email, password, role, city } = parsed.data;
    const normalizedEmail = email.trim().toLowerCase();

    const emailLimit = rateLimit(`register:email:${normalizedEmail}`, 5, 60 * 60 * 1000);
    if (!emailLimit.allowed) {
      return NextResponse.json(rateLimitedMessage(emailLimit), {
        status: 429,
        headers: { "Retry-After": String(emailLimit.retryAfterSeconds) },
      });
    }

    const hashedPassword = await hashPassword(password);

    const user = await prisma.user.create({
      data: {
        name,
        email: normalizedEmail,
        password: hashedPassword,
        role,
        city,
      },
    });

    await createSession(user.id);

    return NextResponse.json(
      {
        message:
          role === "SELLER"
            ? "ثبت‌نام با موفقیت انجام شد. اکنون اطلاعات فروشگاه خود را تکمیل کنید."
            : "ثبت‌نام با موفقیت انجام شد",
        user: {
          id: user.id,
          name: user.name,
          email: user.email,
          phone: user.phone,
          role: user.role,
          city: user.city,
          sellerStatus: null,
        },
      },
      { status: 201 }
    );
  } catch (error) {
    if (error instanceof Error && error.message.includes("Unique constraint")) {
      return NextResponse.json(
        { error: "این ایمیل قبلاً ثبت شده است" },
        { status: 409 }
      );
    }
    console.error("Register error:", error);
    return NextResponse.json({ error: "خطای داخلی سرور" }, { status: 500 });
  }
}