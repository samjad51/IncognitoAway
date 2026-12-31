// What a phone can report. The Android app sends these names (PartnerEvent.kt), so change them together.
// They're fixed lists, so nobody can use the emails to send their own text, and no site or app names are shared.

const DESCRIPTIONS = {
  PROTECTION_STOPPED: {
    NOTIFICATION_ACCESS: "Tab blocking stopped working, because notification access is off.",
    BROWSER_SILENCED: "Tab blocking stopped working in a browser, because its notifications are off.",
    WEB_FILTER_STOPPED: "The web filter stopped.",
    APP_BLOCKING_STOPPED: "App blocking stopped, because accessibility access is off.",
    STRICT_INCOMPLETE: "Some Strict protections are off.",
  },
  PROTECTION_REDUCED: {
    TAB_BLOCKING: "Tab blocking was turned off or reduced in the app.",
    WEB_FILTER: "The web filter was turned off or reduced in the app.",
    FILTER_TYPE: "The web filter was changed to a different type.",
    APP_BLOCKING: "App blocking was turned off or reduced in the app.",
    STRICT: "Strict protection was removed.",
    ACTIVITY_HISTORY: "Activity history was set to record less.",
    ALERTS: "Protection alerts on the phone were turned off. You'll still get these emails.",
  },
  UNLOCK_METHOD_CHANGED: {
    PASSWORD: "Turning off protection now needs the app password, if one is set.",
    DELAY: "Turning off protection now needs an unlock code: one made 3 days earlier, or one from the accountability partner.",
    PARTNER: "Turning off protection now needs an unlock code from the accountability partner.",
    PASSWORD_REMOVED: "The app password was removed.",
  },
  UNLOCK_CODE_CREATED: {
    DELAY: "An unlock code was created on the phone. It can be used to turn off protection in 3 days.",
  },
} as const satisfies Record<string, Record<string, string>>;

export type PartnerEvent = { id: string; description: string; at: number };

const ID = /^[A-Za-z0-9-]{8,64}$/;
const MAX_EVENTS = 50;

/**
 * The events in a request. Ones this version doesn't know are skipped rather than refused, because the phone
 * would otherwise keep sending them and never get past them.
 */
export function parseEvents(value: unknown): PartnerEvent[] {
  if (!Array.isArray(value)) return [];
  return value.slice(0, MAX_EVENTS).flatMap((item): PartnerEvent[] => {
    if (typeof item !== "object" || item === null) return [];
    const { id, type, detail, at } = item as Record<string, unknown>;
    if (typeof id !== "string" || !ID.test(id) || typeof at !== "number" || !Number.isFinite(at)) return [];
    const description = describe(type, detail);
    return description ? [{ id, description, at }] : [];
  });
}

function describe(type: unknown, detail: unknown): string | undefined {
  if (typeof type !== "string" || typeof detail !== "string" || !Object.hasOwn(DESCRIPTIONS, type)) return undefined;
  const details: Record<string, string> = DESCRIPTIONS[type as keyof typeof DESCRIPTIONS];
  return Object.hasOwn(details, detail) ? details[detail] : undefined;
}
