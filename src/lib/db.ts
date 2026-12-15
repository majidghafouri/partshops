import "server-only";
import { prisma } from "./prisma";
import type { Prisma } from "@/generated/prisma/client";
import type { RequestStatus } from "@/generated/prisma/enums";
import type {
  AttachmentView,
  Category,
  OfferView,
  RequestView,
  SellerSummary,
} from "./types";
import { expireStaleRequests } from "./expire";
import { expandCategoryIds } from "./categories";
import { summarizeSellerOffers, type SellerOfferRecord } from "./analytics";
import {
  EMPTY_SELLER_FILTERS,
  hasSellerFilters,
  sortSellerRequests,
  type SellerRequestFilters,
} from "./seller-filters";

const sellerSelect = {
  id: true,
  shopName: true,
  city: true,
  phone: true,
  address: true,
  rating: true,
  totalSales: true,
  status: true,
  description: true,
} satisfies Prisma.SellerProfileSelect;

const offerInclude = {
  seller: { select: sellerSelect },
} satisfies Prisma.OfferInclude;

const attachmentSelect = {
  id: true,
  kind: true,
  mimeType: true,
  size: true,
  durationSeconds: true,
} satisfies Prisma.AttachmentSelect;

const requestInclude = {
  customer: { select: { id: true, name: true, phone: true } },
  items: {
    include: {
      category: { select: { id: true, name: true, icon: true } },
      attachments: { select: attachmentSelect, orderBy: { createdAt: "asc" as const } },
    },
    orderBy: { createdAt: "asc" as const },
  },
  attachments: {
    where: { itemId: null },
    select: attachmentSelect,
    orderBy: { createdAt: "asc" as const },
  },
  offers: { include: offerInclude, orderBy: { createdAt: "asc" as const } },
  acceptedOffer: { include: offerInclude },
  acceptedSeller: { select: sellerSelect },
} satisfies Prisma.PartRequestInclude;

type OfferPayload = Prisma.OfferGetPayload<{ include: typeof offerInclude }>;
type RequestPayload = Prisma.PartRequestGetPayload<{ include: typeof requestInclude }>;

export async function getCategoryTree(): Promise<Category[]> {
  const categories = await prisma.category.findMany({
    orderBy: [{ sortOrder: "asc" }, { name: "asc" }],
    include: {
      _count: { select: { requestItems: true, sellers: true } },
    },
  });

  const mapCategory = (category: (typeof categories)[number]): Category => ({
    id: category.id,
    name: category.name,
    slug: category.slug,
    icon: category.icon,
    parentId: category.parentId,
    sortOrder: category.sortOrder,
    requestCount: category._count.requestItems,
    sellerCount: category._count.sellers,
  });

  const parents = categories.filter((category) => !category.parentId);
  return parents.map((parent) => ({
    ...mapCategory(parent),
    children: categories
      .filter((category) => category.parentId === parent.id)
      .map(mapCategory),
  }));
}

export async function getCategoriesFlat(): Promise<Category[]> {
  const categories = await prisma.category.findMany({
    orderBy: [{ sortOrder: "asc" }, { name: "asc" }],
  });
  return categories.map((category) => ({
    id: category.id,
    name: category.name,
    slug: category.slug,
    icon: category.icon,
    parentId: category.parentId,
    sortOrder: category.sortOrder,
  }));
}

export async function getSellerCategories(sellerId: string) {
  const rows = await prisma.sellerCategory.findMany({
    where: { sellerId },
    include: { category: { select: { id: true, name: true, icon: true, parentId: true } } },
    orderBy: { createdAt: "asc" },
  });
  return rows.map((row) => row.category);
}

export async function getSellerProfileByUserId(userId: string) {
  return prisma.sellerProfile.findUnique({
    where: { userId },
    include: {
      user: { select: { id: true, name: true, email: true, phone: true, city: true } },
      categories: {
        include: { category: { select: { id: true, name: true, icon: true, parentId: true } } },
      },
    },
  });
}

function mapSeller(seller: {
  id: string;
  shopName: string;
  city: string | null;
  phone: string | null;
  address: string | null;
  rating: number;
  totalSales: number;
  status: string;
  description: string | null;
}): SellerSummary {
  return {
    id: seller.id,
    shopName: seller.shopName,
    city: seller.city,
    phone: seller.phone,
    address: seller.address,
    rating: seller.rating,
    totalSales: seller.totalSales,
    status: seller.status as SellerSummary["status"],
    description: seller.description,
  };
}

function mapAttachment(attachment: {
  id: string;
  kind: string;
  mimeType: string;
  size: number;
  durationSeconds: number | null;
}): AttachmentView {
  return {
    id: attachment.id,
    kind: attachment.kind as AttachmentView["kind"],
    mimeType: attachment.mimeType,
    size: attachment.size,
    durationSeconds: attachment.durationSeconds,
    url: `/api/attachments/${attachment.id}`,
  };
}

function mapOffer(offer: OfferPayload, viewerSellerId?: string | null): OfferView {
  return {
    id: offer.id,
    totalPrice: offer.totalPrice,
    deliveryFee: offer.deliveryFee,
    estimatedDeliveryHours: offer.estimatedDeliveryHours,
    note: offer.note,
    status: offer.status,
    createdAt: offer.createdAt.toISOString(),
    seller: mapSeller(offer.seller),
    isMine: viewerSellerId ? offer.sellerId === viewerSellerId : undefined,
  };
}

export function mapRequest(
  request: RequestPayload,
  options: { viewerSellerId?: string | null } = {}
): RequestView {
  const allOffers = request.offers;
  const visibleOffers = options.viewerSellerId
    ? allOffers.filter((offer) => offer.sellerId === options.viewerSellerId)
    : allOffers;
  const myOffer = options.viewerSellerId
    ? visibleOffers.find((offer) => offer.sellerId === options.viewerSellerId)
    : undefined;

  return {
    id: request.id,
    status: request.status,
    createdAt: request.createdAt.toISOString(),
    expiresAt: request.expiresAt.toISOString(),
    closedAt: request.closedAt?.toISOString() ?? null,
    city: request.city,
    address: request.address,
    phone: request.phone,
    plateNumber: request.plateNumber,
    carMake: request.carMake,
    carModel: request.carModel,
    carYear: request.carYear,
    notes: request.notes,
    customer: request.customer,
    items: request.items.map((item) => ({
      id: item.id,
      title: item.title,
      description: item.description,
      brand: item.brand,
      partNumber: item.partNumber,
      quantity: item.quantity,
      notes: item.notes,
      category: item.category,
      attachments: item.attachments.map(mapAttachment),
    })),
    attachments: request.attachments.map(mapAttachment),
    offers: visibleOffers.map((offer) => mapOffer(offer, options.viewerSellerId)),
    offerCount: allOffers.length,
    myOffer: myOffer ? mapOffer(myOffer, options.viewerSellerId) : null,
    acceptedOffer: request.acceptedOffer ? mapOffer(request.acceptedOffer, options.viewerSellerId) : null,
    acceptedSeller: request.acceptedSeller ? mapSeller(request.acceptedSeller) : null,
  };
}

export async function getCustomerRequests(customerId: string, status: "all" | "active" | "expired" | "completed" = "all") {
  await expireStaleRequests();
  const statusFilter: { in: RequestStatus[] } | RequestStatus | undefined = status === "all"
    ? undefined
    : status === "active"
      ? { in: ["OPEN", "ACCEPTED", "SHIPPED"] as RequestStatus[] }
      : status === "expired"
        ? "EXPIRED"
        : { in: ["DELIVERED", "CANCELLED"] as RequestStatus[] };
  const requests = await prisma.partRequest.findMany({
    where: {
      customerId,
      ...(statusFilter ? { status: statusFilter } : {}),
    },
    include: requestInclude,
    orderBy: { createdAt: "desc" },
    take: 50,
  });
  return requests.map((request) => mapRequest(request));
}

export async function getCustomerRequest(id: string, customerId: string) {
  const request = await prisma.partRequest.findUnique({
    where: { id },
    include: requestInclude,
  });
  if (!request || request.customerId !== customerId) return null;
  return mapRequest(request);
}

export async function getSellerRequest(id: string, sellerId: string) {
  const request = await prisma.partRequest.findUnique({
    where: { id },
    include: requestInclude,
  });
  if (!request) return null;

  const selectedCategoryIds = (
    await prisma.sellerCategory.findMany({
      where: { sellerId },
      select: { categoryId: true },
    })
  ).map((row) => row.categoryId);
  const categorySet = new Set(await expandCategoryIds(selectedCategoryIds));
  const hasMatchingCategory = request.items.some((item) => categorySet.has(item.categoryId));
  const isAcceptedSeller = request.acceptedSellerId === sellerId;

  if (request.status !== "OPEN" && !isAcceptedSeller) return null;
  // OPEN requests are visible to approved sellers even when category matching is incomplete.

  const mapped = mapRequest(request, { viewerSellerId: sellerId });
  if (!isAcceptedSeller) {
    return {
      ...mapped,
      address: "پس از پذیرش پیشنهاد، آدرس تحویل نمایش داده می‌شود.",
      phone: null,
      customer: { ...mapped.customer, phone: null },
      hasMatchingCategory,
    };
  }

  return { ...mapped, hasMatchingCategory };
}

export async function getAvailableRequestsForSeller(
  sellerId: string,
  filters: SellerRequestFilters = EMPTY_SELLER_FILTERS,
) {
  await expireStaleRequests();
  const selectedCategoryIds = (
    await prisma.sellerCategory.findMany({
      where: { sellerId },
      select: { categoryId: true },
    })
  ).map((row) => row.categoryId);

  const categoryIds = selectedCategoryIds.length > 0 ? await expandCategoryIds(selectedCategoryIds) : [];
  const categorySet = new Set(categoryIds);
  const textFilters: Prisma.PartRequestWhereInput[] = [];

  if (filters.q) {
    const contains = { contains: filters.q, mode: "insensitive" as const };
    textFilters.push({
      OR: [
        { notes: contains },
        { city: contains },
        { carMake: contains },
        { carModel: contains },
        { plateNumber: contains },
        { items: { some: { OR: [{ title: contains }, { description: contains }, { brand: contains }, { partNumber: contains }, { notes: contains }] } } },
      ],
    });
  }
  if (filters.categoryId) {
    textFilters.push({ items: { some: { categoryId: { in: await expandCategoryIds([filters.categoryId]) } } } });
  }
  if (filters.city) textFilters.push({ city: { contains: filters.city, mode: "insensitive" } });
  if (filters.carMake) textFilters.push({ carMake: { contains: filters.carMake, mode: "insensitive" } });
  if (filters.carModel) textFilters.push({ carModel: { contains: filters.carModel, mode: "insensitive" } });
  if (filters.brand) {
    textFilters.push({ items: { some: { brand: { contains: filters.brand, mode: "insensitive" } } } });
  }
  if (filters.matching === "mine") {
    textFilters.push({ items: { some: { categoryId: { in: categoryIds } } } });
  }

  const requests = await prisma.partRequest.findMany({
    where: {
      status: "OPEN",
      expiresAt: { gt: new Date() },
      ...(textFilters.length > 0 ? { AND: textFilters } : {}),
    },
    include: requestInclude,
    orderBy: { createdAt: "desc" },
    take: hasSellerFilters(filters) ? 200 : 100,
  });

  const mapped = requests.map((request) => {
    const view = mapRequest(request, { viewerSellerId: sellerId });
    return {
      ...view,
      address: "پس از پذیرش پیشنهاد، آدرس تحویل نمایش داده می‌شود.",
      phone: null,
      customer: { ...view.customer, phone: null },
      hasMatchingCategory:
        categorySet.size === 0 ? true : request.items.some((item) => categorySet.has(item.categoryId)),
    };
  });

  const matched = sortSellerRequests(mapped.filter((item) => item.hasMatchingCategory), filters.sort);
  const others = sortSellerRequests(mapped.filter((item) => !item.hasMatchingCategory), filters.sort);
  return [...matched, ...others];
}

// Every request relevant to a seller across all statuses: requests that match
// the seller's categories (open, expired, etc.) plus requests this seller ended
// up accepting. Used by the seller's "all requests" menu with status tabs.
export async function getSellerRequestsForSeller(sellerId: string) {
  await expireStaleRequests();
  const selectedCategoryIds = (
    await prisma.sellerCategory.findMany({
      where: { sellerId },
      select: { categoryId: true },
    })
  ).map((row) => row.categoryId);

  const categoryIds =
    selectedCategoryIds.length > 0 ? await expandCategoryIds(selectedCategoryIds) : [];
  const categorySet = new Set(categoryIds);

  const requests = await prisma.partRequest.findMany({
    where:
      categoryIds.length > 0
        ? {
            OR: [
              { items: { some: { categoryId: { in: categoryIds } } } },
              { acceptedSellerId: sellerId },
            ],
          }
        : { acceptedSellerId: sellerId },
    include: requestInclude,
    orderBy: { createdAt: "desc" },
    take: 100,
  });

  return requests.map((request) => ({
    ...mapRequest(request, { viewerSellerId: sellerId }),
    hasMatchingCategory:
      categorySet.size === 0
        ? true
        : request.items.some((item) => categorySet.has(item.categoryId)),
  }));
}

export async function getSellerOffers(sellerId: string) {
  await expireStaleRequests();
  return prisma.offer.findMany({
    where: {
      sellerId,
      // Only surface offers on requests that are still awaiting a response.
      // Offers on expired/cancelled requests are stale and must not appear
      // as "waiting for response" (tapping them previously 404'd).
      request: { status: "OPEN" },
    },
    include: {
      request: {
        select: {
          id: true,
          status: true,
          createdAt: true,
          expiresAt: true,
          city: true,
          items: {
            include: { category: { select: { id: true, name: true, icon: true } } },
            orderBy: { createdAt: "asc" },
          },
        },
      },
    },
    orderBy: { createdAt: "desc" },
    take: 50,
  });
}

export async function getSellerAcceptedRequests(sellerId: string) {
  await expireStaleRequests();
  const requests = await prisma.partRequest.findMany({
    where: {
      acceptedSellerId: sellerId,
      status: { in: ["ACCEPTED", "SHIPPED", "DELIVERED"] },
    },
    include: requestInclude,
    orderBy: { updatedAt: "desc" },
    take: 50,
  });
  return requests.map((request) => mapRequest(request, { viewerSellerId: sellerId }));
}

export async function getSellerAnalytics(sellerId: string) {
  const rows = await prisma.offer.findMany({
    where: { sellerId },
    select: {
      status: true,
      totalPrice: true,
      deliveryFee: true,
      createdAt: true,
      request: { select: { createdAt: true } },
    },
    orderBy: { createdAt: "desc" },
    take: 2000,
  });
  const offers: SellerOfferRecord[] = rows.map((row) => ({
    status: row.status,
    totalPrice: row.totalPrice,
    deliveryFee: row.deliveryFee,
    createdAt: row.createdAt,
    requestCreatedAt: row.request.createdAt,
  }));
  const [reviewStats, conversations] = await Promise.all([
    prisma.review.aggregate({
      where: { sellerId },
      _avg: { rating: true },
      _count: { id: true },
    }),
    prisma.conversation.count({ where: { sellerId } }),
  ]);
  return {
    ...summarizeSellerOffers(offers),
    reviewCount: reviewStats._count.id,
    averageRating: Math.round((reviewStats._avg.rating ?? 0) * 10) / 10,
    conversations,
  };
}

export async function getRequestReview(requestId: string) {
  return prisma.review.findUnique({
    where: { requestId },
    select: {
      id: true,
      requestId: true,
      sellerId: true,
      rating: true,
      comment: true,
      createdAt: true,
      customer: { select: { name: true } },
    },
  });
}

export async function getSellerReviews(sellerId: string, limit = 20) {
  return prisma.review.findMany({
    where: { sellerId },
    select: {
      id: true,
      requestId: true,
      rating: true,
      comment: true,
      createdAt: true,
      customer: { select: { name: true } },
    },
    orderBy: { createdAt: "desc" },
    take: limit,
  });
}

export async function getCustomerChatSellers(requestId: string, customerId: string) {
  const request = await prisma.partRequest.findUnique({
    where: { id: requestId },
    select: {
      customerId: true,
      offers: {
        select: { seller: { select: { id: true, shopName: true } } },
        orderBy: { createdAt: "asc" },
      },
    },
  });
  if (!request || request.customerId !== customerId) return [];
  const seen = new Set<string>();
  return request.offers
    .map((offer) => offer.seller)
    .filter((seller) => !seen.has(seller.id) && seen.add(seller.id))
    .map((seller) => ({ sellerId: seller.id, shopName: seller.shopName }));
}

export async function getConversationMessages(
  requestId: string,
  sellerId: string,
  viewerUserId: string,
) {
  const conversation = await prisma.conversation.findUnique({
    where: { requestId_sellerId: { requestId, sellerId } },
    select: { id: true },
  });
  if (!conversation) return [];

  await prisma.message.updateMany({
    where: { conversationId: conversation.id, senderId: { not: viewerUserId }, isRead: false },
    data: { isRead: true },
  });

  const messages = await prisma.message.findMany({
    where: { conversationId: conversation.id },
    select: {
      id: true,
      senderId: true,
      body: true,
      createdAt: true,
      sender: { select: { name: true, role: true } },
    },
    orderBy: { createdAt: "asc" },
    take: 200,
  });
  return messages.map((message) => ({
    id: message.id,
    body: message.body,
    createdAt: message.createdAt.toISOString(),
    senderName: message.sender.name,
    isMine: message.senderId === viewerUserId,
    isSeller: message.sender.role === "SELLER",
  }));
}

export async function getAdminSellers(status?: "PENDING" | "APPROVED" | "REJECTED" | "SUSPENDED") {
  return prisma.sellerProfile.findMany({
    where: status ? { status } : undefined,
    include: {
      user: { select: { id: true, name: true, email: true, phone: true } },
      categories: {
        include: { category: { select: { id: true, name: true, icon: true } } },
      },
      _count: { select: { offers: true, acceptedRequests: true } },
    },
    orderBy: [{ status: "asc" }, { createdAt: "desc" }],
  });
}

export async function getAdminRequests(limit = 50) {
  await expireStaleRequests();
  const requests = await prisma.partRequest.findMany({
    include: requestInclude,
    orderBy: { createdAt: "desc" },
    take: limit,
  });
  return requests.map((request) => mapRequest(request));
}

export async function getAdminStats() {
  const [customers, sellers, pendingSellers, openRequests, totalOffers, acceptedRequests] =
    await Promise.all([
      prisma.user.count({ where: { role: "CUSTOMER" } }),
      prisma.sellerProfile.count({ where: { status: "APPROVED" } }),
      prisma.sellerProfile.count({ where: { status: "PENDING" } }),
      prisma.partRequest.count({ where: { status: "OPEN", expiresAt: { gt: new Date() } } }),
      prisma.offer.count(),
      prisma.partRequest.count({ where: { status: "ACCEPTED" } }),
    ]);

  return { customers, sellers, pendingSellers, openRequests, totalOffers, acceptedRequests };
}

export async function getSellerUserIdsForCategories(categoryIds: string[]) {
  const expanded = await expandCategoryIds(categoryIds);
  const rows = await prisma.sellerCategory.findMany({
    where: {
      categoryId: { in: expanded },
      seller: { status: "APPROVED" },
    },
    select: { seller: { select: { userId: true } } },
  });
  return [...new Set(rows.map((row) => row.seller.userId))];
}

export async function getAdminUserIds() {
  const admins = await prisma.user.findMany({
    where: { role: "ADMIN" },
    select: { id: true },
  });
  return admins.map((admin) => admin.id);
}

export async function getRequestForAdmin(id: string) {
  const request = await prisma.partRequest.findUnique({
    where: { id },
    include: requestInclude,
  });
  if (!request) return null;
  return mapRequest(request);
}

export async function saveUserDeliveryDefaults(
  userId: string,
  data: { name?: string; phone?: string; city?: string }
) {
  const update: { name?: string; phone?: string | null; city?: string | null } = {};
  if (data.name?.trim()) update.name = data.name.trim();
  if (data.phone?.trim()) update.phone = data.phone.trim();
  if (data.city?.trim()) update.city = data.city.trim();
  if (Object.keys(update).length === 0) return;
  await prisma.user.update({ where: { id: userId }, data: update }).catch(() => null);
}

export async function getUserDeliveryDefaults(userId: string) {
  const user = await prisma.user.findUnique({
    where: { id: userId },
    select: { name: true, phone: true, city: true },
  });
  if (!user) return null;
  const last = await prisma.partRequest.findFirst({
    where: { customerId: userId },
    orderBy: { createdAt: "desc" },
    select: { phone: true, city: true, address: true, carMake: true, carModel: true, carYear: true, plateNumber: true },
  });
  return {
    name: user.name ?? "",
    phone: user.phone ?? last?.phone ?? "",
    city: user.city ?? last?.city ?? "",
    address: last?.address ?? "",
    carMake: last?.carMake ?? "",
    carModel: last?.carModel ?? "",
    carYear: last?.carYear ?? null,
    plateNumber: last?.plateNumber ?? "",
  };
}

