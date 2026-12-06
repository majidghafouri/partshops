import { NextResponse } from "next/server";
import { readFileSync } from "node:fs";
import path from "node:path";

export const dynamic = "force-dynamic";
export const runtime = "nodejs";

export async function GET() {
  try {
    const gradlePath = path.join(process.cwd(), "native-android", "app", "build.gradle.kts");
    const content = readFileSync(gradlePath, "utf-8");
    const match = content.match(/versionName\s*=\s*"([^"]+)"/);
    const versionName = match ? match[1] : null;
    return NextResponse.json({ versionName });
  } catch {
    return NextResponse.json({ versionName: null }, { status: 500 });
  }
}
