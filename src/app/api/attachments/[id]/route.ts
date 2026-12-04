import { NextRequest, NextResponse } from "next/server";
import { get } from "@vercel/blob";
import { createReadStream } from "node:fs";
import { stat } from "node:fs/promises";
import path from "node:path";
import { Readable } from "node:stream";
import { prisma } from "@/lib/prisma";
import { getSessionUser } from "@/lib/auth";
import { expandCategoryIds } from "@/lib/categories";

export const dynamic = "force-dynamic";
export const runtime = "nodejs";

const UPLOAD_DIR = process.env.UPLOAD_DIR || path.join(process.cwd(), "data", "uploads");

export async function GET(
  request: NextRequest,
  { params }: { params: Promise<{ id: string }> }
) {
  const user = await getSessionUser();
  if (!user) {
    return NextResponse.json({ error: "ابتدا وارد شوید" }, { status: 401 });
  }

  const { id } = await params;
  const attachment = await prisma.attachment.findUnique({
    where: { id },
    select: {
      pathname: true,
      mimeType: true,
      request: {
        select: {
          customerId: true,
          status: true,
          acceptedSellerId: true,
          items: { select: { categoryId: true } },
        },
      },
    },
  });

  if (!attachment) {
    return NextResponse.json({ error: "فایل یافت نشد" }, { status: 404 });
  }

  const partRequest = attachment.request;
  let allowed = user.role === "ADMIN" || partRequest.customerId === user.id;

  if (!allowed && user.sellerProfileId) {
    const isAcceptedSeller = partRequest.acceptedSellerId === user.sellerProfileId;
    allowed = isAcceptedSeller;

    if (!allowed && partRequest.status === "OPEN") {
      const sellerCategoryIds = (
        await prisma.sellerCategory.findMany({
          where: { sellerId: user.sellerProfileId },
          select: { categoryId: true },
        })
      ).map((row) => row.categoryId);
      const categorySet = new Set(await expandCategoryIds(sellerCategoryIds));
      allowed = partRequest.items.some((item) => categorySet.has(item.categoryId));
    }
  }

  if (!allowed) {
    return NextResponse.json({ error: "دسترسی غیرمجاز" }, { status: 403 });
  }

  try {
    // Local disk mode (VPS/self-hosted)
    if (process.env.UPLOAD_STORAGE === "local" || (!process.env.BLOB_READ_WRITE_TOKEN && !process.env.VERCEL)) {
      const abs = path.join(/* turbopackIgnore: true */ UPLOAD_DIR, attachment.pathname);
      const st = await stat(abs).catch(() => null);
      if (!st || !st.isFile()) {
        return NextResponse.json({ error: "فایل یافت نشد" }, { status: 404 });
      }
      const range = request.headers.get("range");
      let start = 0;
      let end = st.size - 1;
      let status = 200;
      const headers = new Headers({
        "Content-Type": attachment.mimeType,
        "Cache-Control": "private, max-age=300",
        "Content-Disposition": "inline",
        "X-Content-Type-Options": "nosniff",
        "Accept-Ranges": "bytes",
      });
      if (range) {
        const m = /^bytes=(\d*)-(\d*)$/.exec(range);
        if (m) {
          start = m[1] ? parseInt(m[1], 10) : 0;
          end = m[2] ? parseInt(m[2], 10) : end;
          if (start <= end && start < st.size) {
            end = Math.min(end, st.size - 1);
            status = 206;
            headers.set("Content-Range", `bytes ${start}-${end}/${st.size}`);
          }
        }
      }
      headers.set("Content-Length", String(end - start + 1));
      const nodeStream = createReadStream(abs, { start, end });
      return new NextResponse(Readable.toWeb(nodeStream) as unknown as BodyInit, { status, headers });
    }

    const range = request.headers.get("range");
    const result = await get(attachment.pathname, {
      access: "private",
      headers: range ? { range } : undefined,
    });

    if (!result || result.stream === null) {
      return NextResponse.json({ error: "فایل یافت نشد" }, { status: 404 });
    }

    const contentRange = result.headers.get("content-range");
    const headers = new Headers({
      "Content-Type": result.blob.contentType ?? attachment.mimeType,
      "Cache-Control": "private, max-age=300",
      "Content-Disposition": "inline",
      "X-Content-Type-Options": "nosniff",
    });

    if (contentRange) {
      headers.set("Accept-Ranges", "bytes");
      headers.set("Content-Range", contentRange);
      headers.set("Content-Length", result.headers.get("content-length") ?? String(result.blob.size));
    } else {
      headers.set("Content-Length", String(result.blob.size));
    }

    return new NextResponse(result.stream, {
      status: contentRange ? 206 : 200,
      headers,
    });
  } catch (error) {
    console.error("Attachment fetch error:", error);
    return NextResponse.json({ error: "خطا در دریافت فایل" }, { status: 500 });
  }
}
