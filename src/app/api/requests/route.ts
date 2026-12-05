import { NextRequest, NextResponse } from "next/server";
import { z } from "zod";
import { head } from "@vercel/blob";
import { randomUUID } from "node:crypto";
import { stat } from "node:fs/promises";
import path from "node:path";
import { validationError } from "@/lib/validation";
import { prisma } from "@/lib/prisma";
import { getSessionUser } from "@/lib/auth";
import { getCustomerRequests, getSellerUserIdsForCategories, saveUserDeliveryDefaults } from "@/lib/db";
import { notifyUsers } from "@/lib/notifications";
import { publishToUsers } from "@/lib/realtime";
import { REQUEST_DURATION_MS } from "@/lib/status";
import {
  ATTACHMENT_LIMITS,
  MAX_AUDIO_FILES,
  MAX_AUDIO_SECONDS,
  MAX_TOTAL_IMAGES,
  MAX_VIDEO_FILES,
  MAX_VIDEO_SECONDS,
  type AttachmentKind,
} from "@/lib/attachments";

const UPLOAD_DIR = process.env.UPLOAD_DIR || path.join(process.cwd(), "data", "uploads");

function isLocalStorageMode() {
  if (process.env.UPLOAD_STORAGE === "local") return true;
  if (process.env.UPLOAD_STORAGE === "blob") return false;
  if (process.env.VERCEL) return false;
  return !process.env.BLOB_READ_WRITE_TOKEN;
}

const attachmentInputSchema = z.object({
  pathname: z.string().min(1),
  kind: z.enum(["IMAGE", "AUDIO", "VIDEO"]),
  durationSeconds: z.number().int().min(0).max(120).optional(),
});

const itemSchema = z.object({
  categoryId: z.string().min(1, "دسته‌بندی هر قطعه الزامی است"),
  title: z.string().min(2, "نام قطعه الزامی است"),
  description: z.string().optional(),
  brand: z.string().optional(),
  partNumber: z.string().optional(),
  quantity: z.number().int().min(1).max(99).default(1),
  notes: z.string().optional(),
  attachments: z.array(attachmentInputSchema).max(MAX_TOTAL_IMAGES).default([]),
});

const createRequestSchema = z.object({
  items: z.array(itemSchema).min(1, "حداقل یک قطعه اضافه کنید").max(20),
  attachments: z.array(attachmentInputSchema).max(2).default([]),
  city: z.string().optional(),
  address: z.string().min(5, "آدرس تحویل الزامی است"),
  phone: z.string().regex(/^09\d{9}$/, "شماره تماس نامعتبر است").optional(),
  plateNumber: z.string().optional(),
  carMake: z.string().optional(),
  carModel: z.string().optional(),
  carYear: z.number().int().min(1300).max(new Date().getFullYear() + 1).optional(),
  notes: z.string().optional(),
});

type AttachmentInput = z.infer<typeof attachmentInputSchema>;

interface ResolvedAttachment {
  pathname: string;
  kind: AttachmentKind;
  url: string;
  mimeType: string;
  size: number;
  durationSeconds: number | null;
}

class AttachmentInputError extends Error {
  field: string;

  constructor(field: string, message: string) {
    super(message);
    this.field = field;
  }
}

async function resolveAttachments(
  inputs: AttachmentInput[],
  userId: string,
  allowedKinds: AttachmentKind[],
  field: string
): Promise<ResolvedAttachment[]> {
  return Promise.all(
    inputs.map(async (input) => {
      if (!allowedKinds.includes(input.kind)) {
        throw new AttachmentInputError(field, `نوع فایل «${ATTACHMENT_LIMITS[input.kind].label}» در این بخش مجاز نیست`);
      }

      if (!input.pathname.startsWith(`requests/${userId}/`)) {
        throw new AttachmentInputError(field, "مسیر فایل بارگذاری‌شده معتبر نیست");
      }

      let mimeType = "";
      let size = 0;
      let url = "";

      if (isLocalStorageMode()) {
        const abs = path.join(UPLOAD_DIR, input.pathname);
        const st = await stat(abs).catch(() => null);
        if (!st || !st.isFile()) {
          throw new AttachmentInputError(field, "فایل بارگذاری‌شده پیدا نشد؛ دوباره تلاش کنید");
        }
        size = st.size;
        const ext = path.extname(input.pathname).toLowerCase();
        mimeType = ext === ".png" ? "image/png"
          : ext === ".jpg" || ext === ".jpeg" ? "image/jpeg"
          : ext === ".webp" ? "image/webp"
          : ext === ".avif" ? "image/avif"
          : ext === ".heic" ? "image/heic"
          : ext === ".heif" ? "image/heif"
          : ext === ".mp4" || ext === ".m4v" ? "video/mp4"
          : ext === ".webm" ? (input.kind === "AUDIO" ? "audio/webm" : "video/webm")
          : ext === ".mov" ? "video/quicktime"
          : ext === ".mp3" ? "audio/mpeg"
          : ext === ".ogg" ? (input.kind === "AUDIO" ? "audio/ogg" : "video/ogg")
          : ext === ".wav" ? "audio/wav"
          : ext === ".m4a" ? "audio/mp4"
          : ext === ".aac" ? "audio/aac"
          : "application/octet-stream";
        url = `/api/attachments/local/${input.pathname}`;
      } else {
        const metadata = await head(input.pathname).catch(() => null);
        if (!metadata) {
          throw new AttachmentInputError(field, "فایل بارگذاری‌شده پیدا نشد؛ دوباره تلاش کنید");
        }
        mimeType = metadata.contentType;
        size = metadata.size;
        url = metadata.url;
      }

      const limit = ATTACHMENT_LIMITS[input.kind];
      if (!(limit.types as readonly string[]).includes(mimeType)) {
        throw new AttachmentInputError(field, `فرمت ${limit.label} انتخاب‌شده مجاز نیست`);
      }
      if (size > limit.max) {
        throw new AttachmentInputError(field, `حجم ${limit.label} بیش از حد مجاز است`);
      }

      if (input.kind === "VIDEO") {
        if (!input.durationSeconds || input.durationSeconds > MAX_VIDEO_SECONDS) {
          throw new AttachmentInputError(field, `مدت ویدیو باید حداکثر ${MAX_VIDEO_SECONDS} ثانیه باشد`);
        }
      }
      if (input.kind === "AUDIO") {
        if (!input.durationSeconds || input.durationSeconds > MAX_AUDIO_SECONDS) {
          throw new AttachmentInputError(field, `مدت پیام صوتی باید حداکثر ${MAX_AUDIO_SECONDS} ثانیه باشد`);
        }
      }

      return {
        ...input,
        url,
        mimeType,
        size,
        durationSeconds: input.durationSeconds ?? null,
      };
    })
  );
}

export async function GET() {
  const user = await getSessionUser();
  if (!user || user.role !== "CUSTOMER") {
    return NextResponse.json({ error: "دسترسی غیرمجاز" }, { status: 403 });
  }
  const requests = await getCustomerRequests(user.id);
  return NextResponse.json({ requests });
}

export async function POST(request: NextRequest) {
  const user = await getSessionUser();
  if (!user || user.role !== "CUSTOMER") {
    return NextResponse.json(
      { error: "برای ثبت درخواست قطعه ابتدا با حساب مشتری وارد شوید" },
      { status: 401 }
    );
  }

  try {
    const body = await request.json();
    const parsed = createRequestSchema.safeParse(body);

    if (!parsed.success) {
      return NextResponse.json(validationError(parsed.error), { status: 400 });
    }

    const data = parsed.data;
    const categoryIds = [...new Set(data.items.map((item) => item.categoryId))];
    const validCategories = await prisma.category.findMany({
      where: { id: { in: categoryIds } },
      select: { id: true },
    });
    if (validCategories.length !== categoryIds.length) {
      return NextResponse.json(
        { error: "یکی از دسته‌بندی‌های انتخاب‌شده معتبر نیست", field: "items" },
        { status: 400 }
      );
    }

    const itemAttachments = await Promise.all(
      data.items.map((item, index) =>
        resolveAttachments(item.attachments, user.id, ["IMAGE"], `items.${index}.attachments`)
      )
    );

    const requestAttachments = await resolveAttachments(
      data.attachments,
      user.id,
      ["AUDIO", "VIDEO"],
      "attachments"
    );

    const audioCount = requestAttachments.filter((item) => item.kind === "AUDIO").length;
    const videoCount = requestAttachments.filter((item) => item.kind === "VIDEO").length;
    if (audioCount > MAX_AUDIO_FILES) {
      throw new AttachmentInputError("attachments", "فقط یک فایل صوتی برای هر درخواست مجاز است");
    }
    if (videoCount > MAX_VIDEO_FILES) {
      throw new AttachmentInputError("attachments", "فقط یک ویدیو برای هر درخواست مجاز است");
    }

    const imageCount = itemAttachments.reduce((sum, items) => sum + items.length, 0);
    if (imageCount > MAX_TOTAL_IMAGES) {
      throw new AttachmentInputError("attachments", `حداکثر ${MAX_TOTAL_IMAGES} تصویر برای هر درخواست مجاز است`);
    }

    const expiresAt = new Date(Date.now() + REQUEST_DURATION_MS);
    const toCreate = (item: ResolvedAttachment) => ({
      kind: item.kind,
      pathname: item.pathname,
      url: item.url,
      mimeType: item.mimeType,
      size: item.size,
      durationSeconds: item.durationSeconds,
    });

    const toStored = <T extends { id: string; url: string }>(row: T) => ({
      ...row,
      url: row.url.startsWith("/api/attachments/local/") ? `/api/attachments/${row.id}` : row.url,
    });

    const created = await prisma.$transaction(async (tx) => {
      const partRequest = await tx.partRequest.create({
        data: {
          customerId: user.id,
          expiresAt,
          city: data.city?.trim() || null,
          address: data.address.trim(),
          phone: data.phone || user.phone || null,
          plateNumber: data.plateNumber?.trim() || null,
          carMake: data.carMake?.trim() || null,
          carModel: data.carModel?.trim() || null,
          carYear: data.carYear ?? null,
          notes: data.notes?.trim() || null,
          items: {
            create: data.items.map((item) => ({
              categoryId: item.categoryId,
              title: item.title.trim(),
              description: item.description?.trim() || null,
              brand: item.brand?.trim() || null,
              partNumber: item.partNumber?.trim() || null,
              quantity: item.quantity,
              notes: item.notes?.trim() || null,
            })),
          },
        },
        include: { items: { orderBy: { createdAt: "asc" } } },
      });

      const attachmentRows = [
        ...requestAttachments.map((item) => ({
          id: randomUUID(),
          ...toCreate(item),
          requestId: partRequest.id,
        })),
        ...data.items.flatMap((_, index) =>
          itemAttachments[index].map((item) => ({
            id: randomUUID(),
            ...toCreate(item),
            requestId: partRequest.id,
            itemId: partRequest.items[index].id,
          }))
        ),
      ];

      if (attachmentRows.length > 0) {
        const storedRows = attachmentRows.map((row) => toStored(row));
        await tx.attachment.createMany({ data: storedRows });
      }

      return partRequest;
    });

    await saveUserDeliveryDefaults(user.id, {
      name: user.name,
      phone: data.phone || user.phone || undefined,
      city: data.city || user.city || undefined,
    });

    let sellerUserIds = await getSellerUserIdsForCategories(categoryIds);
    if (sellerUserIds.length === 0) {
      const fallback = await prisma.sellerProfile.findMany({
        where: { status: "APPROVED" },
        select: { userId: true },
      });
      sellerUserIds = [...new Set(fallback.map((row) => row.userId))];
    }
    const firstItem = created.items[0]?.title ?? "قطعه خودرو";
    const extra = created.items.length > 1 ? ` و ${created.items.length - 1} قطعه دیگر` : "";

    await notifyUsers(
      sellerUserIds.map((sellerUserId) => ({
        userId: sellerUserId,
        type: "NEW_REQUEST" as const,
        title: "درخواست جدید در دسته‌بندی شما",
        message: `درخواست «${firstItem}${extra}» ثبت شد. تا ۳۰ دقیقه فرصت ارسال پیشنهاد دارید.`,
        requestId: created.id,
      }))
    );

    publishToUsers(sellerUserIds, {
      type: "new_request",
      title: "درخواست جدید",
      message: `درخواست «${firstItem}${extra}» در دسته‌بندی شما ثبت شد.`,
      requestId: created.id,
    });

    return NextResponse.json(
      {
        message: "درخواست شما ثبت شد و برای فروشندگان مرتبط ارسال شد",
        request: {
          id: created.id,
          expiresAt: created.expiresAt,
        },
      },
      { status: 201 }
    );
  } catch (error) {
    if (error instanceof AttachmentInputError) {
      return NextResponse.json(
        { error: error.message, field: error.field },
        { status: 400 }
      );
    }
    console.error("Create request error:", error);
    return NextResponse.json({ error: "خطای داخلی سرور" }, { status: 500 });
  }
}
