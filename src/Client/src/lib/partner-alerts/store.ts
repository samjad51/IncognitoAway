export type PartnerStatus = "pending" | "confirmed" | "stopped";

export type Phone = {
  /** SHA-256 of the phone's token. The token itself is never kept. */
  key: string;
  /** The secret in the partner's links. Replaced when the partner changes, so the old partner's links stop working. */
  linkToken: string;
  partnerEmail: string;
  name: string;
  status: PartnerStatus;
  confirmationSent: boolean;
  lastSeenAt: number;
  /** The partner has been told about the current silence. */
  silenceReported: boolean;
  /** Events already emailed, newest last, so a retry doesn't send them again. */
  sentEventIds: string[];
};

export interface PartnerAlertStore {
  get(key: string): Promise<Phone | undefined>;
  findByLink(linkToken: string): Promise<Phone | undefined>;
  all(): Promise<Phone[]>;
  save(phone: Phone): Promise<void>;
  delete(key: string): Promise<void>;
  /** Counts one use of [key]. False, and not counted, if it's already been used [limit] times in the window. */
  allow(key: string, limit: number, windowMs: number, now: number): Promise<boolean>;
}

/** TODO: replace with a real database before release. Everything here is lost when the server restarts. */
export class MemoryStore implements PartnerAlertStore {
  private phones = new Map<string, Phone>();
  private uses = new Map<string, { times: number[]; windowMs: number }>();

  async get(key: string) {
    return copy(this.phones.get(key));
  }

  async findByLink(linkToken: string) {
    return copy([...this.phones.values()].find((phone) => phone.linkToken === linkToken));
  }

  async all() {
    return [...this.phones.values()].map((phone) => structuredClone(phone));
  }

  async save(phone: Phone) {
    this.phones.set(phone.key, structuredClone(phone));
  }

  async delete(key: string) {
    this.phones.delete(key);
  }

  async allow(key: string, limit: number, windowMs: number, now: number) {
    for (const [other, use] of this.uses) {
      if (use.times.every((time) => now - time >= use.windowMs)) this.uses.delete(other);
    }
    const times = (this.uses.get(key)?.times ?? []).filter((time) => now - time < windowMs);
    if (times.length >= limit) return false;
    this.uses.set(key, { times: [...times, now], windowMs });
    return true;
  }
}

function copy(phone: Phone | undefined) {
  return phone && structuredClone(phone);
}
