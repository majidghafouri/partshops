import { NextRequest, NextResponse } from "next/server";
import { getCategoriesFlat, getCategoryTree } from "@/lib/db";

// Public category listing used by the native app and other clients.
// ?flat=1 returns a flat list, otherwise a parent/child tree.
export async function GET(request: NextRequest) {
  const flat = request.nextUrl.searchParams.get("flat") === "1";
  const categories = flat ? await getCategoriesFlat() : await getCategoryTree();
  return NextResponse.json({ categories });
}
