import { createHash, randomBytes } from "node:crypto";
import type { Mail } from "../mailer.ts";
import { confirmationEmail, eventsEmail, removedEmail, silenceEmail } from "./emails.ts";
import type { PartnerEvent } from "./events.ts";
import type { PartnerAlertStore, PartnerStatus, Phone } from "./store.ts";

const HOUR = 60 * 60_000;
const DAY = 24 * HOUR;
/** The app checks in every 6 hours, so this allows for a few missed or late ones. */
export const DEFAULT_SILENCE_MS = DAY;
const FORGET_AFTER_MS = 30 * DAY;
const CONFIRMATIONS_PER_ADDRESS_PER_DAY = 3;
const NEW_PARTNERS_PER_IP_PER_HOUR = 30;
const REMEMBERED_EVENTS = 200;

/** A valid request from a phone. An empty [partnerEmail] means the partner was removed. */
export type Sync = { token: string; partnerEmail: string; name: string; events: PartnerEvent[]; utcOffsetMinutes: number; ip: string };

export class RateLimited extends Error {}

type Options = {
  store: PartnerAlertStore;
  sendMail: (mail: Mail) => Promise<void>;
  siteUrl: string;
  silenceMs?: number;
  now?: () => number;
};

export class PartnerAlerts {
  private readonly store: PartnerAlertStore;
  private readonly sendMail: (mail: Mail) => Promise<void>;
  private readonly siteUrl: string;
  private readonly silenceMs: number;
  private readonly now: () => number;
  private readonly locks = new Map<string, Promise<unknown>>();

  constructor({ store, sendMail, siteUrl, silenceMs = DEFAULT_SILENCE_MS, now = Date.now }: Options) {
    this.store = store;
    this.sendMail = sendMail;
    this.siteUrl = siteUrl;
    this.silenceMs = silenceMs;
    this.now = now;
  }

  /**
   * A phone checking in. If this throws, the phone keeps its events and tries again, so each step is saved as soon
   * as its email is sent.
   */
  sync(request: Sync): Promise<PartnerStatus | "none"> {
    const key = createHash("sha256").update(request.token).digest("hex");
    return this.locked(key, async () => {
      let phone = await this.store.get(key);
      if (phone) {
        phone.lastSeenAt = this.now();
        phone.silenceReported = false;
        await this.store.save(phone);
        // Before any change of partner, so the one on record hears what happened.
        await this.reportEvents(phone, request);
      }

      if (!request.partnerEmail) {
        if (phone) {
          await this.sayGoodbye(phone);
          await this.store.delete(key);
        }
        return "none";
      }

      if (phone?.partnerEmail !== request.partnerEmail) {
        if (!(await this.store.allow(`ip:${request.ip}`, NEW_PARTNERS_PER_IP_PER_HOUR, HOUR, this.now()))) throw new RateLimited();
        if (phone) await this.sayGoodbye(phone);
        phone = {
          key,
          linkToken: randomBytes(32).toString("base64url"),
          partnerEmail: request.partnerEmail,
          name: request.name,
          status: "pending",
          confirmationSent: false,
          lastSeenAt: this.now(),
          silenceReported: false,
          sentEventIds: phone?.sentEventIds ?? [],
        };
      }
      phone.name = request.name;
      await this.store.save(phone);
      await this.askToConfirm(phone);
      return phone.status;
    });
  }

  /** What the partner's link is for, or undefined if it no longer works. */
  async lookup(linkToken: string): Promise<{ name: string; status: PartnerStatus } | undefined> {
    const phone = await this.store.findByLink(linkToken);
    return phone && { name: phone.name, status: phone.status };
  }

  /** The partner accepting or stopping alerts. False if the link no longer works. */
  async respond(linkToken: string, status: "confirmed" | "stopped"): Promise<boolean> {
    const found = await this.store.findByLink(linkToken);
    if (!found) return false;
    return this.locked(found.key, async () => {
      const phone = await this.store.get(found.key);
      if (phone?.linkToken !== linkToken) return false; // the partner was changed in the meantime
      await this.store.save({ ...phone, status });
      return true;
    });
  }

  /** Emails partners of phones that have gone quiet, and forgets phones that have been quiet for a month. */
  async checkSilentPhones(): Promise<void> {
    for (const { key } of await this.store.all()) {
      try {
        await this.locked(key, async () => {
          const phone = await this.store.get(key);
          if (!phone) return;
          const silentFor = this.now() - phone.lastSeenAt;
          if (silentFor >= this.silenceMs && phone.status === "confirmed" && !phone.silenceReported) {
            await this.sendMail(silenceEmail(this.recipient(phone), Math.max(1, Math.floor(silentFor / HOUR))));
            await this.store.save({ ...phone, silenceReported: true });
          } else if (silentFor >= FORGET_AFTER_MS) {
            await this.store.delete(key);
          }
        });
      } catch (error) {
        // Tried again at the next check. One bad address mustn't stop the others.
        console.error("[partner-alerts] Couldn't report a silent phone:", error);
      }
    }
  }

  private async reportEvents(phone: Phone, { events, utcOffsetMinutes }: Sync) {
    if (phone.status !== "confirmed") return;
    const seen = new Set(phone.sentEventIds);
    const fresh = events.filter((event) => !seen.has(event.id) && seen.add(event.id));
    if (fresh.length === 0) return;
    // A phone's clock can be wrong. Never show a time in the future, or one from before we'd have heard of it.
    const now = this.now();
    const shown = fresh.map((event) => ({ ...event, at: Math.min(now, Math.max(event.at, now - FORGET_AFTER_MS)) }));
    await this.sendMail(eventsEmail(this.recipient(phone), shown, utcOffsetMinutes));
    phone.sentEventIds = [...phone.sentEventIds, ...fresh.map((event) => event.id)].slice(-REMEMBERED_EVENTS);
    await this.store.save(phone);
  }

  /** Only partners who accepted: the others were never getting alerts. */
  private async sayGoodbye(phone: Phone) {
    if (phone.status === "confirmed") await this.sendMail(removedEmail(phone.partnerEmail, phone.name));
  }

  /** If it can't be sent now, the phone's next check-in tries again. */
  private async askToConfirm(phone: Phone) {
    if (phone.status !== "pending" || phone.confirmationSent) return;
    if (!(await this.store.allow(`to:${phone.partnerEmail}`, CONFIRMATIONS_PER_ADDRESS_PER_DAY, DAY, this.now()))) return;
    await this.sendMail(confirmationEmail(this.recipient(phone)));
    phone.confirmationSent = true;
    await this.store.save(phone);
  }

  private recipient(phone: Phone) {
    return { to: phone.partnerEmail, name: phone.name, link: `${this.siteUrl}/partner-alerts?token=${phone.linkToken}` };
  }

  /** Runs one task at a time per phone, so overlapping requests can't undo each other or send an email twice. */
  private locked<T>(key: string, task: () => Promise<T>): Promise<T> {
    const result = (this.locks.get(key) ?? Promise.resolve()).then(task);
    const settled = result.then(() => {}, () => {}).then(() => {
      if (this.locks.get(key) === settled) this.locks.delete(key);
    });
    this.locks.set(key, settled);
    return result;
  }
}
