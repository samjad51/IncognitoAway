import { SITE } from "@/content/site";
import { sendMail } from "../mailer";
import { DEFAULT_SILENCE_MS, PartnerAlerts } from "./service";
import { MemoryStore } from "./store";

const CHECK_EVERY_MS = 15 * 60_000;

// Next.js bundles routes, pages and instrumentation separately, so a plain variable wouldn't be shared between them.
const shared = globalThis as typeof globalThis & { partnerAlerts?: PartnerAlerts; partnerAlertsTimer?: NodeJS.Timeout };

export function partnerAlerts(): PartnerAlerts {
  return (shared.partnerAlerts ??= new PartnerAlerts({
    store: new MemoryStore(),
    sendMail,
    siteUrl: process.env.SITE_URL ?? SITE.url,
    silenceMs: silenceMs(),
  }));
}

/** Called once, when the server starts. */
export function startSilenceChecks() {
  clearInterval(shared.partnerAlertsTimer);
  shared.partnerAlertsTimer = setInterval(
    () => partnerAlerts().checkSilentPhones().catch((error) => console.error("[partner-alerts] Check failed:", error)),
    Math.min(CHECK_EVERY_MS, silenceMs() / 4),
  );
  shared.partnerAlertsTimer.unref();
}

/** PARTNER_SILENCE_MINUTES shortens the wait for testing. It's ignored in production. */
function silenceMs(): number {
  const minutes = process.env.NODE_ENV === "production" ? NaN : Number(process.env.PARTNER_SILENCE_MINUTES);
  return minutes > 0 ? minutes * 60_000 : DEFAULT_SILENCE_MS;
}
