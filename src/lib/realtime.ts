import type { RealtimeEvent } from "./types";

interface Client {
  id: string;
  userId: string;
  createdAt: number;
  send: (event: RealtimeEvent) => void;
}

// A single user can legitimately have several tabs/native clients open, but an
// unbounded number would leak sockets. New streams over the cap are refused
// (the EventSource client backs off and retries) rather than evicting an
// existing stream, which would cause a reconnect cascade.
const MAX_CLIENTS_PER_USER = 8;

const globalForRealtime = globalThis as unknown as {
  __partshopRealtimeClients?: Map<string, Map<string, Client>>;
};

const clients =
  globalForRealtime.__partshopRealtimeClients ??
  (globalForRealtime.__partshopRealtimeClients = new Map<string, Map<string, Client>>());

export interface RealtimeClientHandlers {
  send: (event: RealtimeEvent) => void;
}

export function hasRealtimeCapacity(userId: string): boolean {
  return (clients.get(userId)?.size ?? 0) < MAX_CLIENTS_PER_USER;
}

export function addRealtimeClient(
  userId: string,
  handlers: RealtimeClientHandlers,
): (() => void) | null {
  let userClients = clients.get(userId);
  if (!userClients) {
    userClients = new Map();
    clients.set(userId, userClients);
  }
  if (userClients.size >= MAX_CLIENTS_PER_USER) return null;

  const clientId = crypto.randomUUID();
  userClients.set(clientId, {
    id: clientId,
    userId,
    createdAt: Date.now(),
    send: handlers.send,
  });

  return () => {
    const current = clients.get(userId);
    if (!current) return;
    current.delete(clientId);
    if (current.size === 0) clients.delete(userId);
  };
}

export function publishToUser(userId: string, event: RealtimeEvent): void {
  const userClients = clients.get(userId);
  if (!userClients) return;
  const payload = { ...event, at: event.at ?? Date.now() };
  for (const [id, client] of userClients) {
    try {
      client.send(payload);
    } catch {
      // Drop dead clients immediately instead of waiting for their abort handler.
      userClients.delete(id);
    }
  }
  if (userClients.size === 0) clients.delete(userId);
}

export function publishToUsers(userIds: string[], event: RealtimeEvent): void {
  for (const userId of new Set(userIds)) {
    publishToUser(userId, event);
  }
}

export function connectedUserCount(): number {
  return clients.size;
}

export function connectedClientCount(): number {
  let total = 0;
  for (const userClients of clients.values()) total += userClients.size;
  return total;
}
