export type NotificationSound = "notification" | "expire" | "update_order";

const EXPIRE_TYPES = new Set(["REQUEST_EXPIRED", "request_expired"]);
const UPDATE_TYPES = new Set([
  "OFFER_ACCEPTED",
  "OFFER_ACCEPTED_CUSTOMER",
  "OFFER_REJECTED",
  "REQUEST_CANCELLED",
  "REQUEST_SHIPPED",
  "REQUEST_DELIVERED",
  "REQUEST_CLOSED",
  "SELLER_APPROVED",
  "SELLER_REJECTED",
  "offer_accepted",
  "offer_accepted_customer",
  "offer_rejected",
  "request_cancelled",
  "request_shipped",
  "request_delivered",
  "request_closed",
  "seller_approved",
  "seller_rejected",
]);

const CHANNEL_BY_SOUND: Record<NotificationSound, string> = {
  notification: "partshop_new_order",
  expire: "partshop_expire",
  update_order: "partshop_update_order",
};

export function soundForType(type: string): NotificationSound {
  if (EXPIRE_TYPES.has(type)) return "expire";
  if (UPDATE_TYPES.has(type)) return "update_order";
  return "notification";
}

export function channelForSound(sound: string | undefined | null): string | undefined {
  if (!sound) return undefined;
  return CHANNEL_BY_SOUND[sound as NotificationSound];
}

export function isAudibleNotification(type: string): boolean {
  return (
    EXPIRE_TYPES.has(type) ||
    UPDATE_TYPES.has(type) ||
    type === "NEW_REQUEST" ||
    type === "OFFER_RECEIVED" ||
    type === "NEW_MESSAGE" ||
    type === "REVIEW_RECEIVED" ||
    type === "new_request" ||
    type === "offer_received" ||
    type === "new_message" ||
    type === "review_received"
  );
}
