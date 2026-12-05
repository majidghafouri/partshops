import type { AttachmentView } from "@/lib/types";

export default function AttachmentGallery({
  attachments,
  className,
}: {
  attachments: AttachmentView[];
  className?: string;
}) {
  if (attachments.length === 0) return null;
  const images = attachments.filter((item) => item.kind === "IMAGE");
  const audio = attachments.find((item) => item.kind === "AUDIO");
  const video = attachments.find((item) => item.kind === "VIDEO");

  return (
    <div className={`space-y-3 ${className ?? ""}`}>
      {images.length > 0 && (
        <div className="grid grid-cols-3 gap-2">
          {images.map((image) => (
            <a
              key={image.id}
              href={image.url}
              target="_blank"
              rel="noreferrer"
              className="group relative block overflow-hidden rounded-lg border border-border bg-surface"
            >
              {/* eslint-disable-next-line @next/next/no-img-element */}
              <img
                src={image.url}
                alt="تصویر قطعه"
                loading="lazy"
                className="h-24 w-full object-cover transition-transform group-hover:scale-105"
              />
              <span className="absolute bottom-1 left-1 rounded-md bg-black/60 px-1.5 py-0.5 text-[10px] text-white">
                مشاهده
              </span>
            </a>
          ))}
        </div>
      )}

      {audio && (
        <div className="rounded-xl border border-border bg-surface p-3">
          <div className="mb-2 flex items-center justify-between gap-2">
            <p className="text-[11px] text-muted">پیام صوتی مشتری</p>
            <a href={audio.url} target="_blank" rel="noreferrer" className="text-[11px] font-medium text-primary">
              پخش / دانلود
            </a>
          </div>
          <audio controls preload="none" src={audio.url} className="h-10 w-full" />
        </div>
      )}

      {video && (
        <div className="rounded-xl border border-border bg-surface p-3">
          <div className="mb-2 flex items-center justify-between gap-2">
            <p className="text-[11px] text-muted">ویدیو مشتری</p>
            <a href={video.url} target="_blank" rel="noreferrer" className="text-[11px] font-medium text-primary">
              پخش / دانلود
            </a>
          </div>
          <video controls preload="metadata" src={video.url} className="max-h-64 w-full rounded-lg bg-black" />
        </div>
      )}
    </div>
  );
}
