import "server-only";
import { initializeApp, cert, getApps, type AppOptions } from "firebase-admin/app";
import { getMessaging, type Messaging } from "firebase-admin/messaging";

let messaging: Messaging | null = null;

export function getFcmMessaging(): Messaging | null {
  if (messaging) return messaging;
  if (!process.env.FIREBASE_PROJECT_ID || !process.env.FIREBASE_CLIENT_EMAIL || !process.env.FIREBASE_PRIVATE_KEY) {
    return null;
  }
  if (getApps().length === 0) {
    const options: AppOptions = {
      credential: cert({
        projectId: process.env.FIREBASE_PROJECT_ID,
        clientEmail: process.env.FIREBASE_CLIENT_EMAIL,
        privateKey: process.env.FIREBASE_PRIVATE_KEY.replace(/\\n/g, "\n"),
      }),
    };
    initializeApp(options);
  }
  messaging = getMessaging();
  return messaging;
}

export interface FcmPayload {
  type: string;
  title: string;
  body: string;
  requestId?: string | null;
  notificationId?: string;
  sound?: string;
  clickAction?: string;
}

const SOUND_CHANNEL_MAP: Record<string, string> = {
  notification: "partshop_new_order",
  expire: "partshop_expire",
  update_order: "partshop_update_order",
};

function channelForSound(sound: string | undefined): string | undefined {
  if (!sound) return undefined;
  return SOUND_CHANNEL_MAP[sound];
}

export async function sendFcmToToken(
  token: string,
  payload: FcmPayload,
): Promise<{ success: boolean; error?: string }> {
  const msg = getFcmMessaging();
  if (!msg) {
    return { success: false, error: "FCM is not configured (set FIREBASE_* env vars)." };
  }
  try {
    const channelId = channelForSound(payload.sound);
    const androidConfig: Record<string, unknown> = {
      priority: "high",
      notification: {
        sound: payload.sound ?? "default",
        clickAction: payload.clickAction ?? `REQUEST_DETAIL_${payload.requestId ?? ""}`,
      },
    };
    if (channelId) {
      (androidConfig.notification as Record<string, unknown>).channelId = channelId;
    }
    const apnsConfig = {
      headers: { "apns-priority": "10" },
      payload: { aps: { sound: payload.sound ?? "default", badge: 1 } },
    };
    await msg.send({
      token,
      notification: { title: payload.title, body: payload.body },
      data: {
        type: payload.type,
        title: payload.title,
        body: payload.body,
        requestId: payload.requestId ?? "",
        notificationId: payload.notificationId ?? "",
        sound: payload.sound ?? "default",
      },
      android: androidConfig,
      apns: apnsConfig,
    });
    return { success: true };
  } catch (error: unknown) {
    const message = error instanceof Error ? error.message : "FCM send failed";
    return { success: false, error: message };
  }
}
