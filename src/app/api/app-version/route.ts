import { NextResponse } from "next/server";
import { readFileSync } from "node:fs";
import path from "node:path";

export const dynamic = "force-dynamic";

export async function GET() {
  try {
    const versionPath = path.join(process.cwd(), "public", "version.txt");
    const version = readFileSync(versionPath, "utf-8").trim();
    return NextResponse.json({ versionName: version });
  } catch {
    return NextResponse.json({ versionName: null }, { status: 500 });
  }
}
