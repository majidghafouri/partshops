import { getSessionUser } from "@/lib/auth";
import { addRealtimeClient, hasRealtimeCapacity } from "@/lib/realtime";
import type { RealtimeEvent } from "@/lib/types";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

const HEARTBEAT_MS = 20_000;
// Recycle long-lived streams so a wedged proxy connection cannot hold a client
// forever; EventSource reconnects with the `retry` hint below.
const MAX_CONNECTION_MS = 25 * 60 * 1000;

export async function GET(request: Request) {
  const user = await getSessionUser();
  if (!user) {
    return new Response("Unauthorized", { status: 401 });
  }

  if (!hasRealtimeCapacity(user.id)) {
    return new Response("Too many connections", {
      status: 429,
      headers: { "Retry-After": "30", "Cache-Control": "no-store" },
    });
  }

  const encoder = new TextEncoder();
  let unsubscribe = () => {};
  let heartbeat: ReturnType<typeof setInterval> | undefined;
  let lifetime: ReturnType<typeof setTimeout> | undefined;
  let closed = false;
  let eventId = 0;

  const stream = new ReadableStream<Uint8Array>({
    start(controller) {
      const cleanup = () => {
        if (closed) return;
        closed = true;
        if (heartbeat) clearInterval(heartbeat);
        if (lifetime) clearTimeout(lifetime);
        unsubscribe();
        try {
          controller.close();
        } catch {
          // already closed
        }
      };

      const enqueue = (chunk: string) => {
        if (closed) return false;
        try {
          controller.enqueue(encoder.encode(chunk));
          return true;
        } catch {
          cleanup();
          return false;
        }
      };

      const send = (event: RealtimeEvent) => {
        eventId += 1;
        enqueue(`id: ${eventId}\nevent: ${event.type}\ndata: ${JSON.stringify(event)}\n\n`);
      };

      enqueue("retry: 5000\n\n");
      send({ type: "connected", title: "اتصال زنده برقرار شد" });

      const detach = addRealtimeClient(user.id, { send });
      if (!detach) {
        cleanup();
        return;
      }
      unsubscribe = detach;

      heartbeat = setInterval(() => {
        send({ type: "ping", at: Date.now() });
      }, HEARTBEAT_MS);

      lifetime = setTimeout(cleanup, MAX_CONNECTION_MS);

      if (request.signal.aborted) {
        cleanup();
      } else {
        request.signal.addEventListener("abort", cleanup, { once: true });
      }
    },
    cancel() {
      if (closed) return;
      closed = true;
      if (heartbeat) clearInterval(heartbeat);
      if (lifetime) clearTimeout(lifetime);
      unsubscribe();
    },
  });

  return new Response(stream, {
    headers: {
      "Content-Type": "text/event-stream; charset=utf-8",
      "Cache-Control": "no-cache, no-transform",
      Connection: "keep-alive",
      "X-Accel-Buffering": "no",
    },
  });
}
