"use client";

import { useState } from "react";
import { Loader2, Star } from "lucide-react";

export interface ReviewCardData {
  id: string;
  rating: number;
  comment?: string | null;
  customerName?: string;
  createdAt: string;
}

export default function ReviewForm({
  requestId,
  initialReview,
  canReview,
}: {
  requestId: string;
  initialReview?: ReviewCardData | null;
  canReview: boolean;
}) {
  const [review, setReview] = useState<ReviewCardData | null>(initialReview ?? null);
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState("");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  if (review) {
    return (
      <section className="rounded-2xl border border-success/30 bg-success/5 p-5">
        <h2 className="font-bold text-sm text-success">امتیاز مشتری</h2>
        <div className="mt-3 flex items-center gap-1 text-warning">
          {Array.from({ length: 5 }, (_, index) => (
            <Star key={index} className={`w-4 h-4 ${index < review.rating ? "fill-current" : "opacity-30"}`} />
          ))}
          <span className="mr-2 text-xs font-bold text-foreground">
            {new Intl.NumberFormat("fa-IR").format(review.rating)} از ۵
          </span>
        </div>
        {review.comment && <p className="mt-2 text-xs leading-relaxed text-muted">{review.comment}</p>}
        {review.customerName && <p className="mt-2 text-[10px] text-muted">{review.customerName}</p>}
      </section>
    );
  }

  if (!canReview) return null;

  async function submit(event: React.FormEvent) {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      const res = await fetch(`/api/requests/${requestId}/reviews`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ rating, comment: comment.trim() || undefined }),
      });
      const data = await res.json();
      if (!res.ok) {
        setError(data.error || "خطا در ثبت امتیاز");
        return;
      }
      setReview({
        id: String(data.review?.id ?? ""),
        rating,
        comment: comment.trim(),
        createdAt: new Date().toISOString(),
      });
      window.dispatchEvent(new CustomEvent("partshop:realtime", { detail: { type: "review_submitted" } }));
    } catch {
      setError("خطا در برقراری ارتباط با سرور");
    } finally {
      setSaving(false);
    }
  }

  return (
    <form onSubmit={submit} className="rounded-2xl border border-primary/30 bg-primary/5 p-5">
      <h2 className="font-bold text-sm">به فروشنده امتیاز دهید</h2>
      <p className="mt-1 text-xs text-muted">نظر شما در امتیاز فروشگاه و تجربه سایر مشتریان تأثیرگذار است.</p>
      <div className="mt-3 flex items-center gap-1" dir="ltr">
        {Array.from({ length: 5 }, (_, index) => (
          <button
            key={index}
            type="button"
            onClick={() => setRating(index + 1)}
            aria-label={`${index + 1} ستاره`}
            className="p-1 text-warning"
          >
            <Star className={`w-6 h-6 ${index < rating ? "fill-current" : "opacity-30"}`} />
          </button>
        ))}
      </div>
      <textarea
        value={comment}
        onChange={(event) => setComment(event.target.value)}
        maxLength={500}
        rows={3}
        placeholder="نظر خود را بنویسید (اختیاری)"
        className="mt-3 w-full rounded-xl bg-background border border-border px-3 py-2 text-xs resize-none focus:outline-none focus:border-primary"
      />
      {error && <p className="mt-2 text-[11px] text-danger">{error}</p>}
      <button
        type="submit"
        disabled={saving}
        className="mt-3 inline-flex items-center gap-2 rounded-xl bg-primary px-4 py-2.5 text-xs font-bold text-white disabled:opacity-50"
      >
        {saving && <Loader2 className="w-4 h-4 animate-spin" />}
        ثبت امتیاز
      </button>
    </form>
  );
}
