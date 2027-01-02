"use server";

import { getActivityEntries, type ActivityPage } from "@/lib/api";

export type PageResult = { page: ActivityPage } | { error: "not-found" | "unavailable" };

const TOKEN = /^[\w-]+\.[\w-]+\.[\w-]+$/;
const ID = /^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/;

/** Returns encrypted activity. The browser decrypts it, and never sends the app password. */
export async function loadActivity(token: string, after?: string): Promise<PageResult> {
  if (!matches(TOKEN, token) || (after !== undefined && !matches(ID, after))) {
    return { error: "unavailable" };
  }
  try {
    const page = await getActivityEntries(token, after);
    return page ? { page } : { error: "not-found" };
  } catch (error) {
    console.error("[activity] Couldn't load activity:", error);
    return { error: "unavailable" };
  }
}

/** Arguments come from the browser, so they may not be strings. */
function matches(pattern: RegExp, value: unknown) {
  return typeof value === "string" && pattern.test(value);
}
