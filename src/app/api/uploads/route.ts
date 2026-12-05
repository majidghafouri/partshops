import { NextRequest, NextResponse } from "next/server";
import {
  handleUploadPresigned,
  type HandleUploadPresignedBody,
} from "@vercel/blob/client";
import { issueSignedToken } from "@vercel/blob";
import { mkdir, writeFile } from "node:fs/promises";
import path from "node:path";
import { getSessionUser } from "@/lib/auth";
import { ATTACHMENT_LIMITS, isAttachmentKind } from "@/lib/attachments";

export const runtime = "nodejs";

const UPLOAD_DIR = process.env.UPLOAD_DIR || path.join(process.cwd(), "public", "uploads");

function isLocalStorageMode() {
  if (process.env.UPLOAD_STORAGE === "local") return true;
  if (process.env.UPLOAD_STORAGE === "blob") return false;
  // Default to blob on Vercel; default to local on self-hosted when no blob token.
  if (process.env.VERCEL) return false;
  return !process.env.BLOB_READ_WRITE_TOKEN;
}

function safeName(name: string) {
  const cleaned = name.replace(/[^\p{L}\p{N}._-]+/gu, "-").replace(/-+/g, "-").replace(/^-|-$/g, "");
  return cleaned || "file";
}

async function handleLocalUpload(request: NextRequest, userId: string) {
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

  const pathname = `requests/${userId}/${crypto.randomUUID()}-${safeName(file.name)}`;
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
}

export async function POST(request: NextRequest) {
  const user = await getSessionUser();
  if (!user || user.role !== "CUSTOMER") {
    return NextResponse.json(
      { error: "برای بارگذاری فایل باید با حساب مشتری وارد شوید", field: "attachments" },
      { status: 403 }
    );
  }

  // Local-disk upload path (VPS/self-hosted). Accepts multipart form data.
  const contentType = request.headers.get("content-type") || "";
  if (isLocalStorageMode() || contentType.includes("multipart/form-data")) {
    try {
      return await handleLocalUpload(request, user.id);
    } catch (error) {
      console.error("Local upload error:", error);
      return NextResponse.json({ error: "بارگذاری فایل انجام نشد؛ دوباره تلاش کنید", field: "attachments" }, { status: 500 });
    }
  }

  let body: HandleUploadPresignedBody;
  try {
    body = (await request.json()) as HandleUploadPresignedBody;
  } catch {
    return NextResponse.json(
      { error: "درخواست بارگذاری نامعتبر است", field: "attachments" },
      { status: 400 }
    );
  }

  try {
    const result = await handleUploadPresigned({
      body,
      request,
      getSignedToken: async (pathname, clientPayload) => {
        const prefix = `requests/${user.id}/`;
        if (!pathname.startsWith(prefix)) {
          throw new Error("مسیر بارگذاری نامعتبر است");
        }

        let payload: { kind?: unknown } = {};
        try {
          payload = JSON.parse(clientPayload ?? "{}");
        } catch {
          throw new Error("اطلاعات فایل نامعتبر است");
        }

        if (!isAttachmentKind(payload.kind)) {
          throw new Error("نوع فایل نامعتبر است");
        }

        const limit = ATTACHMENT_LIMITS[payload.kind];
        const validUntil = new Date().getTime() + 60 * 60 * 1000;
        const token = await issueSignedToken({
          pathname,
          operations: ["put"],
          allowedContentTypes: [...limit.types],
          maximumSizeInBytes: limit.max,
          validUntil,
        });

        return {
          token,
          urlOptions: {
            allowedContentTypes: [...limit.types],
            maximumSizeInBytes: limit.max,
            validUntil,
            addRandomSuffix: false,
            allowOverwrite: false,
          },
        };
      },
    });

    return NextResponse.json(result);
  } catch (error) {
    const message = error instanceof Error && /[\u0600-\u06FF]/.test(error.message)
      ? error.message
      : "بارگذاری فایل انجام نشد؛ دوباره تلاش کنید";
    return NextResponse.json({ error: message, field: "attachments" }, { status: 400 });
  }
}

