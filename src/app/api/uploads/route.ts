import { NextRequest, NextResponse } from "next/server";
import { mkdir, writeFile } from "node:fs/promises";
import path from "node:path";
import { getSessionUser } from "@/lib/auth";
import { ATTACHMENT_LIMITS, isAttachmentKind } from "@/lib/attachments";

export const runtime = "nodejs";

const UPLOAD_DIR = process.env.UPLOAD_DIR || path.join(process.cwd(), "public", "uploads");

function safeName(name: string) {
  const cleaned = name.replace(/[^\p{L}\p{N}._-]+/gu, "-").replace(/-+/g, "-").replace(/^-|-$/g, "");
  return cleaned || "file";
}

export async function POST(request: NextRequest) {
  const user = await getSessionUser();
  if (!user || user.role !== "CUSTOMER") {
    return NextResponse.json(
      { error: "برای بارگذاری فایل باید با حساب مشتری وارد شوید", field: "attachments" },
      { status: 403 }
    );
  }

  try {
    const form = await request.formData();
    const file = form.get("file");
    const kind = form.get("kind");
    if (!(file instanceof File)) {
      return NextResponse.json({ error: "فایل نامعتبر است", field: "attachments" }, { status: 400 });
    }
    if (!isAttachmentKind(kind)) {
      return NextResponse.json({ error: "نوع فایل نامعتبر است", field: "attachments" }, { status: 400 });
    }
    const limit = ATTACHMENT_LIMITS[kind];
    if (!(limit.types as readonly string[]).includes(file.type)) {
      return NextResponse.json({ error: "فرمت فایل مجاز نیست", field: "attachments" }, { status: 400 });
    }
    if (file.size > limit.max) {
      return NextResponse.json({ error: "حجم فایل بیش از حد مجاز است", field: "attachments" }, { status: 400 });
    }

    const pathname = `requests/${user.id}/${crypto.randomUUID()}-${safeName(file.name)}`;
    const abs = path.join(UPLOAD_DIR, pathname);
    try {
      await mkdir(path.dirname(abs), { recursive: true });
      await writeFile(abs, Buffer.from(await file.arrayBuffer()));
    } catch (err) {
      const code = (err as NodeJS.ErrnoException | undefined)?.code;
      if (code === "EACCES" || code === "EPERM") {
        return NextResponse.json(
          { error: "دسترسی نوشتن فایل روی سرور وجود ندارد (تنظیم پوشه uploads).", field: "attachments" },
          { status: 500 }
        );
      }
      throw err;
    }

    return NextResponse.json({ type: "local", pathname, url: `/api/attachments/local/${pathname}` });
  } catch (error) {
    console.error("Local upload error:", error);
    return NextResponse.json({ error: "بارگذاری فایل انجام نشد؛ دوباره تلاش کنید", field: "attachments" }, { status: 500 });
  }
}
