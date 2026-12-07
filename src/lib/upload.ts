import type { AttachmentKind } from "@/lib/attachments";

export interface UploadedMedia {
  pathname: string;
  kind: AttachmentKind;
  durationSeconds?: number;
  previewUrl: string;
}

export async function uploadMedia({
  file,
  kind,
  onProgress,
}: {
  userId: string;
  file: File;
  kind: AttachmentKind;
  onProgress?: (percentage: number) => void;
}): Promise<UploadedMedia> {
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
