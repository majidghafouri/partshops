import { NextRequest, NextResponse } from "next/server";
import { z } from "zod";
import { prisma } from "@/lib/prisma";
import { createSession, hashPassword } from "@/lib/auth";

const schema = z.object({
  idToken: z.string().min(20, "توکن گوگل نامعتبر است"),
});

interface GoogleTokenInfo {
  aud?: string;
  sub?: string;
  email?: string;
  email_verified?: boolean | string;
  name?: string;
  picture?: string;
  error_description?: string;
}

// Native Android Google Sign-In: the app obtains an ID token through
// Credential Manager and exchanges it here for a session cookie.
export async function POST(request: NextRequest) {
  try {
    const body = await request.json();
    const parsed = schema.safeParse(body);
    if (!parsed.success) {
      return NextResponse.json(
        { error: "توکن گوگل نامعتبر است", field: "idToken" },
        { status: 400 }
      );
    }

    const clientId = process.env.GOOGLE_CLIENT_ID;
    if (!clientId) {
      return NextResponse.json(
        { error: "ورود با گوگل هنوز پیکربندی نشده است", field: "google" },
        { status: 503 }
      );
    }

    const tokenRes = await fetch(
      `https://oauth2.googleapis.com/tokeninfo?id_token=${encodeURIComponent(parsed.data.idToken)}`,
      { cache: "no-store" }
    );
    const info = (await tokenRes.json()) as GoogleTokenInfo;

    if (!tokenRes.ok || !info.sub) {
      return NextResponse.json(
        { error: "توکن گوگل معتبر نیست", field: "google" },
        { status: 401 }
      );
    }

    if (info.aud !== clientId) {
      return NextResponse.json(
        { error: "توکن گوگل برای این برنامه صادر نشده است", field: "google" },
        { status: 401 }
      );
    }

    const emailVerified = info.email_verified === true || info.email_verified === "true";
    const email = emailVerified ? info.email?.toLowerCase() : undefined;

    let user = await prisma.user.findUnique({ where: { googleId: info.sub } });

    if (!user && email) {
      user = await prisma.user.findUnique({ where: { email } });
      if (user) {
        user = await prisma.user.update({
          where: { id: user.id },
          data: { googleId: info.sub, avatar: info.picture ?? user.avatar },
        });
      }
    }

    if (!user) {
      const randomPassword = await hashPassword(crypto.randomUUID() + crypto.randomUUID());
      try {
        user = await prisma.user.create({
          data: {
            name: info.name ?? "کاربر گوگل",
            email,
            password: randomPassword,
            googleId: info.sub,
            avatar: info.picture,
            role: "CUSTOMER",
          },
        });
      } catch (error) {
        if (error instanceof Error && error.message.includes("Unique constraint")) {
          return NextResponse.json(
            { error: "این ایمیل قبلاً با روش دیگری ثبت شده است", field: "google" },
            { status: 409 }
          );
        }
        throw error;
      }
    }

    await createSession(user.id);

    return NextResponse.json({
      message: "ورود موفق",
      user: {
        id: user.id,
        name: user.name,
        email: user.email,
        phone: user.phone,
        role: user.role,
        city: user.city,
        sellerStatus: null,
      },
    });
  } catch (error) {
    console.error("Google native auth error:", error);
    return NextResponse.json({ error: "خطای داخلی سرور" }, { status: 500 });
  }
}
