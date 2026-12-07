import { NextRequest, NextResponse } from "next/server";
import { z } from "zod";
import { validationError } from "@/lib/validation";
import { prisma } from "@/lib/prisma";
import { getSessionUser } from "@/lib/auth";

const phoneSchema = z
  .string()
  .trim()
  .regex(/^09\d{9}$/, "شماره موبایل باید با ۰۹ شروع شده و ۱۱ رقم باشد");

const schema = z.object({
  name: z.string().min(2, "نام الزامی است").optional(),
  city: z.string().optional(),
  phone: z.union([phoneSchema, z.literal(""), z.null()]).optional(),
});

export async function PATCH(request: NextRequest) {
  const user = await getSessionUser();
  if (!user) {
    return NextResponse.json({ error: "دسترسی غیرمجاز" }, { status: 401 });
  }

  try {
    const body = await request.json();
    const parsed = schema.safeParse(body);
    if (!parsed.success) {
      return NextResponse.json(validationError(parsed.error), { status: 400 });
    }

    const data: { name?: string; city?: string; phone?: string | null } = {
      name: parsed.data.name?.trim() || undefined,
      city: parsed.data.city?.trim() || undefined,
    };

    if (parsed.data.phone !== undefined) {
      const phone = parsed.data.phone?.trim();
      data.phone = phone ? phone : null;
    }

    await prisma.user.update({
      where: { id: user.id },
      data,
    });

    return NextResponse.json({ message: "اطلاعات حساب به‌روزرسانی شد" });
  } catch (error) {
    console.error("Update account error:", error);
    if (
      error &&
      typeof error === "object" &&
      "code" in error &&
      (error as { code?: string }).code === "P2002"
    ) {
      return NextResponse.json(
        { error: "این شماره موبایل قبلاً برای حساب دیگری ثبت شده است" },
        { status: 400 },
      );
    }
    return NextResponse.json({ error: "خطای داخلی سرور" }, { status: 500 });
  }
}