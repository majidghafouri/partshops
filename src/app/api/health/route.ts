import { NextResponse } from "next/server";
import { readFileSync } from "node:fs";
import path from "node:path";
import { prisma } from "@/lib/prisma";

export const dynamic = "force-dynamic";
export const runtime = "nodejs";

function readVersion(): string | null {
  try {
    return readFileSync(path.join(process.cwd(), "public", "version.txt"), "utf-8").trim();
  } catch {
    return null;
  }
}

export async function GET() {
  const startedAt = Date.now();
  let dbOk = false;

  try {
    await prisma.$queryRaw`SELECT 1`;
    dbOk = true;
  } catch (error) {
    console.error("[health] database check failed", error);
  }

  return NextResponse.json(
    {
      ok: dbOk,
      service: "partshops",
      version: readVersion(),
      db: dbOk ? "up" : "down",
      uptimeSeconds: Math.round(process.uptime()),
      latencyMs: Date.now() - startedAt,
      timestamp: new Date().toISOString(),
    },
    {
      status: dbOk ? 200 : 503,
      headers: {
        "Cache-Control": "no-store, no-cache, must-revalidate, max-age=0",
      },
    }
  );
}
