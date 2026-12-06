import { NextResponse } from "next/server";

export const dynamic = "force-dynamic";

export async function GET() {
  const versionName = process.env.APP_VERSION ?? null;
  return NextResponse.json({ versionName });
}
