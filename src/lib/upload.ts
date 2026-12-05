import { uploadPresigned } from "@vercel/blob/client";
import type { AttachmentKind } from "@/lib/attachments";

export interface UploadedMedia {
  pathname: string;
  kind: AttachmentKind;
  durationSeconds?: number;
  previewUrl: string;
}

function safeFileName(name: string) {
  const cleaned = name
    .replace(/[^\p{L}\p{N}._-]+/gu, "-")
    .replace(/-+/g, "-")
    .replace(/^-|-$/g, "");
  return cleaned || "file";
}

export async function uploadMedia({
  userId,
  file,
  kind,
  onProgress,
}: {
  userId: string;
  file: File;
  kind: AttachmentKind;
  onProgress?: (percentage: number) => void;
}): Promise<UploadedMedia> {
  // Local disk upload via multipart endpoint (works on VPS and local dev).
  if (process.env.NEXT_PUBLIC_UPLOAD_STORAGE !== "blob") {
    const form = new FormData();
    form.set("file", file);
    form.set("kind", kind);

    const json = await new Promise<{ pathname?: string; error?: string }>((resolve, reject) => {
      const xhr = new XMLHttpRequest();
      xhr.open("POST", "/api/uploads");
      xhr.upload.onprogress = (event) => {
        if (event.lengthComputable) onProgress?.((event.loaded / event.total) * 100);
      };
      xhr.onload = () => {
        try {
          resolve(JSON.parse(xhr.responseText || "{}"));
        } catch {
          reject(new Error("پاسخ نامعتبر از سرور بارگذاری دریافت شد"));
        }
      };
      xhr.onerror = () => reject(new Error("اتصال به سرور بارگذاری برقرار نشد؛ دوباره تلاش کنید"));
      xhr.send(form);
    });

    if (!json.pathname) throw new Error(json.error || "بارگذاری فایل انجام نشد؛ دوباره تلاش کنید");
    onProgress?.(100);
    return {
      pathname: json.pathname,
      kind,
      previewUrl: URL.createObjectURL(file),
    };
  }

  const pathname = `requests/${userId}/${crypto.randomUUID()}-${safeFileName(file.name)}`;
  const result = await uploadPresigned(pathname, file, {
    access: "private",
    handleUploadUrl: "/api/uploads",
    clientPayload: JSON.stringify({ kind }),
    contentType: file.type || undefined,
    multipart: kind === "VIDEO",
    onUploadProgress: (event) => onProgress?.(event.percentage),
  });

  return {
    pathname: result.pathname,
    kind,
    previewUrl: URL.createObjectURL(file),
  };
}
