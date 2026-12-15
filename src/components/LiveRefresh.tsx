"use client";

import { useEffect, useRef } from "react";
import { useRouter } from "next/navigation";
import { isAudibleNotification } from "@/lib/notification-sound";

const NOTIFY_SOUND = "/sounds/notification.wav";

const DEFAULT_EVENTS = [
  "connected",
  "new_request",
  "offer_received",
  "offer_accepted",
  "offer_accepted_customer",
  "offer_rejected",
  "request_closed",
  "request_expired",
  "request_cancelled",
  "request_shipped",
  "request_delivered",
  "seller_approved",
  "seller_rejected",
  "new_message",
  "review_received",
  "NEW_REQUEST",
  "OFFER_RECEIVED",
  "OFFER_ACCEPTED",
  "OFFER_ACCEPTED_CUSTOMER",
  "OFFER_REJECTED",
  "REQUEST_CLOSED",
  "REQUEST_EXPIRED",
  "REQUEST_CANCELLED",
  "REQUEST_SHIPPED",
  "REQUEST_DELIVERED",
  "SELLER_APPROVED",
  "SELLER_REJECTED",
  "SELLER_REGISTERED",
  "NEW_MESSAGE",
  "REVIEW_RECEIVED",
];

export default function LiveRefresh({
  types,
  intervalMs = 20000,
  showBadge = true,
}: {
  types?: string[];
  intervalMs?: number;
  showBadge?: boolean;
}) {
  const router = useRouter();
  const eventKey = (types ?? DEFAULT_EVENTS).join(",");

  const audioRef = useRef<HTMLAudioElement | null>(null);

  useEffect(() => {
    const eventNames = eventKey.split(",");
    let closed = false;
    let source: EventSource | null = null;
    let reconnectTimer: ReturnType<typeof setTimeout> | undefined;
    let watchdog: ReturnType<typeof setTimeout> | undefined;
    let attempt = 0;

    const playSound = () => {
      try {
        if (!audioRef.current) {
          audioRef.current = new Audio(NOTIFY_SOUND);
          audioRef.current.preload = "auto";
          audioRef.current.volume = 0.9;
        }
        const audio = audioRef.current;
        audio.currentTime = 0;
        void audio.play().catch(() => {});
      } catch {
        // ignore autoplay/unsupported errors
      }
    };

    const handle = (event: Event) => {
      const message = event as MessageEvent;
      try {
        const data = message.data ? JSON.parse(message.data) : {};
        window.dispatchEvent(new CustomEvent("partshop:realtime", { detail: data }));
        if (data.type && data.type !== "connected") {
          if (isAudibleNotification(String(data.type))) playSound();
          router.refresh();
        }
      } catch {
        router.refresh();
      }
    };

    const detach = () => {
      if (!source) return;
      source.onopen = null;
      source.onerror = null;
      source.onmessage = null;
      source.close();
      source = null;
    };

    const armWatchdog = () => {
      if (watchdog) clearTimeout(watchdog);
      watchdog = setTimeout(() => {
        if (closed) return;
        detach();
        scheduleReconnect();
      }, 60_000);
    };

    const scheduleReconnect = () => {
      if (closed || reconnectTimer) return;
      const base = Math.min(30_000, 1_000 * 2 ** attempt);
      const jitter = Math.floor(Math.random() * Math.min(1_000, base / 2));
      attempt += 1;
      reconnectTimer = setTimeout(() => {
        reconnectTimer = undefined;
        connect();
      }, base + jitter);
    };

    const connect = () => {
      if (closed) return;
      source = new EventSource("/api/realtime/stream");
      source.onopen = () => {
        attempt = 0;
        armWatchdog();
      };
      source.onmessage = handle;
      for (const name of eventNames) {
        source.addEventListener(name, handle as EventListener);
      }
      source.addEventListener("ping", armWatchdog);
      source.onerror = () => {
        detach();
        scheduleReconnect();
      };
    };

    connect();

    const interval = setInterval(() => {
      if (!closed) router.refresh();
    }, intervalMs);

    return () => {
      closed = true;
      detach();
      if (reconnectTimer) clearTimeout(reconnectTimer);
      if (watchdog) clearTimeout(watchdog);
      clearInterval(interval);
    };
  }, [eventKey, intervalMs, router]);

  if (!showBadge) return null;

  return (
    <span className="inline-flex items-center gap-1.5 text-[10px] text-success">
      <span className="relative flex h-2 w-2">
        <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-success opacity-60" />
        <span className="relative inline-flex rounded-full h-2 w-2 bg-success" />
      </span>
      به‌روزرسانی زنده
    </span>
  );
}
