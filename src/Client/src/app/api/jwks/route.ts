import { UNLOCK_PUBLIC_KEYS } from "@/lib/unlock-keys";

/** The app uses these to check unlock codes. Cached briefly, so a removed key stops working soon after. */
export async function GET() {
  return Response.json({ keys: UNLOCK_PUBLIC_KEYS }, { headers: { "Cache-Control": "public, max-age=300" } });
}
