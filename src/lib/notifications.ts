import "server-only";
import { prisma } from "./prisma";
import { publishToUser } from "./realtime";
import { sendFcmToToken, type FcmPayload } from "./fcm";
import { soundForType } from "./notification-sound";
import type { NotificationType } from "@/generated/prisma/enums";

interface NotifyInput {
  userId: string;
  type: NotificationType;
  title: string;
  message: string;
  requestId?: string | null;
}

function isInvalidTokenError(error: string | undefined): boolean {
  if (!error) return false;
  return /registration-token-not-registered|invalid-registration-token|invalid-argument|requested entity was not found/i.test(
    error,
  );
}

function clickActionFor(requestId: string | null | undefined): string | undefined {
  return requestId ? `REQUEST_DETAIL_${requestId}` : undefined;
}

async function deliverPush(
  userId: string,
  token: string,
  input: { type: string; title: string; message: string; requestId?: string | null },
  notificationId: string,
): Promise<void> {
  const payload: FcmPayload = {
    type: input.type,
    title: input.title,
    body: input.message,
    requestId: input.requestId ?? null,
    notificationId,
    sound: soundForType(String(input.type)),
    clickAction: clickActionFor(input.requestId),
    ttlSeconds: 3600,
    collapseKey: "partshop",
  };
  const result = await sendFcmToToken(token, payload);
  if (result.success) return;
  if (isInvalidTokenError(result.error)) {
    await prisma.user.updateMany({
      where: { id: userId, fcmToken: token },
      data: { fcmToken: null },
    });
    return;
  }
  console.warn(`FCM send failed for user ${userId}: ${result.error ?? "unknown error"}`);
}

export async function notifyUser(input: NotifyInput) {
  const notification = await prisma.notification.create({
    data: {
      userId: input.userId,
      type: input.type,
      title: input.title,
      message: input.message,
      requestId: input.requestId ?? null,
    },
  });

  publishToUser(input.userId, {
    type: input.type,
    title: input.title,
    message: input.message,
    requestId: input.requestId ?? null,
    payload: { notificationId: notification.id },
  });

  const user = await prisma.user.findUnique({
    where: { id: input.userId },
    select: { fcmToken: true },
  });
  if (user?.fcmToken) {
    await deliverPush(input.userId, user.fcmToken, input, notification.id);
  }

  return notification;
}

export async function notifyUsers(inputs: NotifyInput[]) {
  if (inputs.length === 0) return [];
  const created = await prisma.notification.createManyAndReturn({
    data: inputs.map((input) => ({
      userId: input.userId,
      type: input.type,
      title: input.title,
      message: input.message,
      requestId: input.requestId ?? null,
    })),
  });

  const userIds = [...new Set(inputs.map((input) => input.userId))];
  const users = await prisma.user.findMany({
    where: { id: { in: userIds } },
    select: { id: true, fcmToken: true },
  });
  const tokenById = new Map(users.map((user) => [user.id, user.fcmToken]));

  for (const notification of created) {
    publishToUser(notification.userId, {
      type: notification.type,
      title: notification.title,
      message: notification.message,
      requestId: notification.requestId,
      payload: { notificationId: notification.id },
    });
  }

  const pushes: Promise<void>[] = [];
  for (const notification of created) {
    const token = tokenById.get(notification.userId);
    if (!token) continue;
    pushes.push(
      deliverPush(
        notification.userId,
        token,
        {
          type: notification.type,
          title: notification.title,
          message: notification.message,
          requestId: notification.requestId,
        },
        notification.id,
      ),
    );
  }
  await Promise.allSettled(pushes);

  return created;
}

export async function getUnreadNotificationCount(userId: string): Promise<number> {
  return prisma.notification.count({ where: { userId, isRead: false } });
}

export async function getRecentNotifications(userId: string, limit = 50) {
  return prisma.notification.findMany({
    where: { userId },
    orderBy: { createdAt: "desc" },
    take: limit,
  });
}
