import { partnerAlerts } from "@/lib/partner-alerts";
import { parseEvents } from "@/lib/partner-alerts/events";
import { RateLimited } from "@/lib/partner-alerts/service";
import { normaliseEmail } from "@/lib/unlock-code";

const MAX_BODY = 32_000;
/** 32 random bytes in base64url, made by the phone. */
const TOKEN = /^Bearer ([A-Za-z0-9_-]{43})$/;
/** Must match PartnerAlerts.normaliseName in the app. No full stops or slashes, so a name can't be a link. */
const NAME = /^[\p{L}\p{M}][\p{L}\p{M} '’-]{0,39}$/u;

/** The Android app checks in here every 6 hours, and whenever something its accountability partner should know about happens. */
export async function POST(request: Request) {
  const token = TOKEN.exec(request.headers.get("authorization") ?? "")?.[1];
  if (!token) return Response.json({ error: "unauthorized" }, { status: 401 });

  const body = await readJson(request);
  if (!body) return badRequest();
  const removed = body.partnerEmail === "";
  const partnerEmail = removed ? "" : normaliseEmail(body.partnerEmail);
  const name = typeof body.name === "string" ? body.name.trim() : "";
  if (partnerEmail === null || (!removed && !NAME.test(name))) return badRequest();
  const offset = Number(body.utcOffsetMinutes);

  try {
    const status = await partnerAlerts().sync({
      token,
      partnerEmail,
      name,
      events: parseEvents(body.events),
      utcOffsetMinutes: Math.abs(offset) <= 14 * 60 ? offset : 0,
      ip: request.headers.get("x-forwarded-for")?.split(",")[0].trim() || "unknown",
    });
    return Response.json({ status });
  } catch (error) {
    if (error instanceof RateLimited) return Response.json({ error: "rate limited" }, { status: 429 });
    console.error("[partner-alerts] Sync failed:", error);
    return Response.json({ error: "unavailable" }, { status: 503 });
  }
}

function badRequest() {
  return Response.json({ error: "bad request" }, { status: 400 });
}

async function readJson(request: Request): Promise<Record<string, unknown> | null> {
  if (Number(request.headers.get("content-length")) > MAX_BODY) return null;
  try {
    const text = await request.text();
    if (text.length > MAX_BODY) return null;
    const value: unknown = JSON.parse(text);
    return typeof value === "object" && value !== null ? (value as Record<string, unknown>) : null;
  } catch {
    return null;
  }
}
