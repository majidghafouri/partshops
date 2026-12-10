import { NextRequest, NextResponse } from "next/server";
import { z } from "zod";
import { validationError } from "@/lib/validation";
import { prisma } from "@/lib/prisma";
import { verifyPassword, createSession } from "@/lib/auth";
import { clientIp, rateLimit, rateLimitedMessage } from "@/lib/rate-limit";
import { writeAuditLog } from "@/lib/audit";

const loginSchema = z
  .object({
    identifier: z.string().email("ایمیل نامعتبر است"),
    password: z.string().min(1, "رمز عبور الزامی است"),
  });

export async function POST(request: NextRequest) {
  const ip = clientIp(request);
  const ipLimit = rateLimit(`login:ip:${ip}`, 50, 15 * 60 * 1000);
  if (!ipLimit.allowed) {
    return NextResponse.json(rateLimitedMessage(ipLimit), {
      status: 429,
      headers: { "Retry-After": String(ipLimit.retryAfterSeconds) },
    });
  }

  try {
    const body = await request.json();
    const parsed = loginSchema.safeParse(body);

    if (!parsed.success) {
      return NextResponse.json(validationError(parsed.error), { status: 400 });
    }

    const email = parsed.data.identifier.trim().toLowerCase();

    const emailLimit = rateLimit(`login:email:${email}`, 10, 15 * 60 * 1000);
    if (!emailLimit.allowed) {
      return NextResponse.json(rateLimitedMessage(emailLimit), {
        status: 429,
        headers: { "Retry-After": String(emailLimit.retryAfterSeconds) },
      });
    }

    const user = await prisma.user.findUnique({ where: { email } });

    if (!user || !(await verifyPassword(parsed.data.password, user.password))) {
      return NextResponse.json(
        { error: "ایمیل یا رمز عبور اشتباه است" },
        { status: 401 }
      );
    }

    await createSession(user.id);

    if (user.role === "ADMIN") {
      await writeAuditLog({
        actor: { id: user.id, email: user.email },
        action: "admin.login",
        ip,
      });
    }

    return NextResponse.json({
      message: "ورود موفق",
      user: {
        id: user.id,
        name: user.name,
        email: user.email,
        phone: user.phone,
        role: user.role,
      },
    });
  } catch (error) {
    console.error("Login error:", error);
    return NextResponse.json({ error: "خطای داخلی سرور" }, { status: 500 });
  }
}
