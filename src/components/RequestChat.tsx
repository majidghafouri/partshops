"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { Loader2, MessageCircle, Send } from "lucide-react";
import type { ChatMessageView, ChatSellerOption } from "@/lib/types";
import { formatTime } from "@/lib/status";

export default function RequestChat({
  requestId,
  sellers,
  initialSellerId = "",
}: {
  requestId: string;
  sellers: ChatSellerOption[];
  initialSellerId?: string;
}) {
  const [sellerId, setSellerId] = useState(initialSellerId || sellers[0]?.sellerId || "");
  const [messages, setMessages] = useState<ChatMessageView[]>([]);
  const [canSend, setCanSend] = useState(true);
  const [draft, setDraft] = useState("");
  const [loading, setLoading] = useState(false);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const bottomRef = useRef<HTMLDivElement>(null);

  const load = useCallback(
    async (silent = false) => {
      if (!sellerId) return;
      if (!silent) setLoading(true);
      try {
        const res = await fetch(`/api/requests/${requestId}/messages?sellerId=${encodeURIComponent(sellerId)}`, {
          cache: "no-store",
        });
        const data = await res.json();
        if (!res.ok) {
          if (!silent) setError(data.error || "خطا در بارگذاری پیام‌ها");
          return;
        }
        setMessages(data.messages ?? []);
        setCanSend(data.canSend ?? false);
        setError(null);
      } catch {
        if (!silent) setError("خطا در برقراری ارتباط با سرور");
      } finally {
        setLoading(false);
      }
    },
    [requestId, sellerId],
  );

  useEffect(() => {
    const initialLoad = setTimeout(() => void load(true), 0);
    const interval = setInterval(() => void load(true), 8000);
    const onRealtime = (event: Event) => {
      const detail = (event as CustomEvent).detail as { requestId?: string; type?: string } | undefined;
      if (
        detail?.requestId === requestId &&
        (detail.type === "new_message" || detail.type === "NEW_MESSAGE")
      ) {
        void load(true);
      }
    };
    window.addEventListener("partshop:realtime", onRealtime);
    return () => {
      clearTimeout(initialLoad);
      clearInterval(interval);
      window.removeEventListener("partshop:realtime", onRealtime);
    };
  }, [load, requestId]);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ block: "nearest" });
  }, [messages]);

  async function send(event: React.FormEvent) {
    event.preventDefault();
    const body = draft.trim();
    if (!body || !sellerId || sending) return;
    setSending(true);
    setError(null);
    try {
      const res = await fetch(`/api/requests/${requestId}/messages`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ sellerId, body }),
      });
      const data = await res.json();
      if (!res.ok) {
        setError(data.error || "خطا در ارسال پیام");
        return;
      }
      setMessages((current) => [...current, data.message]);
      setDraft("");
    } catch {
      setError("خطا در برقراری ارتباط با سرور");
    } finally {
      setSending(false);
    }
  }

  if (sellers.length === 0) return null;

  return (
    <section className="rounded-2xl border border-border bg-surface p-5">
      <div className="flex items-center justify-between gap-3">
        <h2 className="font-bold text-sm flex items-center gap-2">
          <MessageCircle className="w-4 h-4 text-primary" />
          گفتگو درباره سفارش
        </h2>
        {sellers.length > 1 && (
          <select
            value={sellerId}
            onChange={(event) => setSellerId(event.target.value)}
            className="max-w-40 rounded-lg bg-background border border-border px-2 py-1.5 text-[11px]"
          >
            {sellers.map((seller) => (
              <option key={seller.sellerId} value={seller.sellerId}>
                {seller.shopName}
              </option>
            ))}
          </select>
        )}
      </div>

      <div className="mt-4 h-64 overflow-y-auto rounded-xl border border-border bg-background/50 p-3 space-y-2">
        {loading && messages.length === 0 ? (
          <div className="flex h-full items-center justify-center text-xs text-muted">
            <Loader2 className="w-4 h-4 animate-spin" />
          </div>
        ) : messages.length === 0 ? (
          <p className="flex h-full items-center justify-center text-center text-xs text-muted">
            هنوز پیامی رد و بدل نشده است. اولین پیام را شما بفرستید.
          </p>
        ) : (
          messages.map((message) => (
            <div key={message.id} className={`flex ${message.isMine ? "justify-start" : "justify-end"}`}>
              <div
                className={`max-w-[80%] rounded-xl px-3 py-2 text-xs leading-relaxed ${
                  message.isMine ? "bg-primary/15 text-foreground" : "bg-surface-hover text-foreground"
                }`}
              >
                <p className="whitespace-pre-wrap">{message.body}</p>
                <p className="mt-1 text-[9px] text-muted">
                  {message.senderName} · {formatTime(message.createdAt)}
                </p>
              </div>
            </div>
          ))
        )}
        <div ref={bottomRef} />
      </div>

      {error && <p className="mt-2 text-[11px] text-danger">{error}</p>}

      {canSend ? (
        <form onSubmit={send} className="mt-3 flex items-end gap-2">
          <input
            value={draft}
            onChange={(event) => setDraft(event.target.value)}
            placeholder="پیام خود را بنویسید..."
            maxLength={1000}
            className="h-11 flex-1 rounded-xl bg-background border border-border px-3 text-xs focus:outline-none focus:border-primary"
          />
          <button
            type="submit"
            disabled={sending || !draft.trim()}
            className="h-11 px-4 rounded-xl bg-primary text-white text-xs font-bold disabled:opacity-50 flex items-center gap-1.5"
          >
            {sending ? <Loader2 className="w-4 h-4 animate-spin" /> : <Send className="w-4 h-4" />}
            ارسال
          </button>
        </form>
      ) : (
        <p className="mt-3 text-[11px] text-muted">این درخواست بسته شده است و ارسال پیام ممکن نیست.</p>
      )}
    </section>
  );
}
