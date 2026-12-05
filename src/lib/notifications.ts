import "server-only";
import { prisma } from "./prisma";
import { publishToUser, publishToUsers } from "./realtime";
import { sendFcmToToken } from "./fcm";
import type { NotificationType } from "@/generated/prisma/enums";

interface NotifyInput {
  userId: string;
  type: NotificationType;
  title: string;
  message: string;
  requestId?: string | null;
}

function soundForType(type: NotificationType): string {
  switch (type) {
    case "REQUEST_EXPIRED":
      return "expire";
    case "OFFER_ACCEPTED":
    case "OFFER_REJECTED":
    case "REQUEST_SHIPPED":
    case "REQUEST_DELIVERED":
    case "REQUEST_CLOSED":
      return "update_order";
    default:
      return "notification";
  }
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
    await sendFcmToToken(user.fcmToken, {
      type: input.type,
      title: input.title,
      body: input.message,
      requestId: input.requestId ?? null,
      notificationId: notification.id,
      sound: soundForType(input.type),
      clickAction: input.requestId ? `REQUEST_DETAIL_${input.requestId}` : undefined,
    });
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

  const byUser = new Map<string, { fcmToken: string | null; notifications: typeof created }>();
  for (const notification of created) {
    publishToUser(notification.userId, {
      type: notification.type,
      title: notification.title,
      message: notification.message,
      requestId: notification.requestId,
      payload: { notificationId: notification.id },
    });
    let acc = byUser.get(notification.userId);
    if (!acc) {
      acc = { fcmToken: null, notifications: [] };
      byUser.set(notification.userId, acc);
    }
    acc.notifications.push(notification);
  }

  for (const [userId, acc] of byUser) {
    const user = await prisma.user.findUnique({
      where: { id: userId },
      select: { fcmToken: true },
    });
    if (!user?.fcmToken) continue;
    for (const notification of acc.notifications) {
      await sendFcmToToken(user.fcmToken, {
        type: notification.type,
        title: notification.title,
        body: notification.message,
        requestId: notification.requestId ?? null,
        notificationId: notification.id,
        sound: soundForType(notification.type),
        clickAction: notification.requestId ? `REQUEST_DETAIL_${notification.requestId}` : undefined,
      });
    }
  }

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

export function broadcastToUsers(userIds: string[], event: Parameters<typeof publishToUsers>[1]) {
  publishToUsers(userIds, event);
}
