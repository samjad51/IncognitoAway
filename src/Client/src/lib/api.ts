/** Calls the API (src/Api) from the server. Browsers never call it directly. */

export type PartnerStatus = "pending" | "confirmed" | "stopped";
export type PartnerInvitation = { name: string; status: PartnerStatus };

export type ActivityHistory = { deviceId: string; iterations: number };
export type ActivityPage = { entries: { id: string; ciphertext: string }[]; nextAfter?: string };

export class ApiError extends Error {
  constructor(readonly status: number) {
    super(`The API answered with status ${status}`);
  }
}

/** Emails an unlock code to an accountability partner. */
export async function sendUnlockCode(partnerEmail: string): Promise<void> {
  await call("/unlock-codes", { method: "POST", body: { partnerEmail } });
}

/** What a partner's link is for, or undefined if it no longer works. */
export async function getInvitation(linkToken: string): Promise<PartnerInvitation | undefined> {
  try {
    const response = await call("/partner-alerts/invitation", { token: linkToken });
    return (await response.json()) as PartnerInvitation;
  } catch (error) {
    if (isUnknownLink(error)) return undefined;
    throw error;
  }
}

/** The partner accepting or stopping alerts. Does nothing if the link no longer works. */
export async function respondToInvitation(linkToken: string, answer: "confirmed" | "stopped"): Promise<void> {
  try {
    await call("/partner-alerts/invitation", { method: "PUT", token: linkToken, body: { answer } });
  } catch (error) {
    if (!isUnknownLink(error)) throw error;
  }
}

/** What's needed, with the app password, to decrypt a phone's activity. Undefined if the link no longer works. */
export async function getActivityHistory(linkToken: string): Promise<ActivityHistory | undefined> {
  try {
    const response = await call("/activity-history", { token: linkToken });
    return (await response.json()) as ActivityHistory;
  } catch (error) {
    if (isUnknownLink(error)) return undefined;
    throw error;
  }
}

/** A page of encrypted activity, or undefined if the link no longer works. */
export async function getActivityEntries(linkToken: string, after?: string): Promise<ActivityPage | undefined> {
  try {
    const response = await call(`/activity-history/entries${after ? `?after=${after}` : ""}`, { token: linkToken });
    return (await response.json()) as ActivityPage;
  } catch (error) {
    if (isUnknownLink(error)) return undefined;
    throw error;
  }
}

/** The API answers 401 to a token that it didn't sign or that has expired, and 404 to one for a partner who was changed or removed. */
function isUnknownLink(error: unknown) {
  return error instanceof ApiError && (error.status === 401 || error.status === 404);
}

async function call(path: string, { method = "GET", token, body }: { method?: string; token?: string; body?: object }) {
  const baseUrl = process.env.API_BASE_URL;
  if (!baseUrl) throw new Error("API_BASE_URL isn't set");
  const apiKey = process.env.API_KEY;
  if (!apiKey) throw new Error("API_KEY isn't set");
  const headers = new Headers({ "X-API-Key": apiKey });
  if (token) headers.set("Authorization", `Bearer ${encodeURIComponent(token)}`);
  if (body) headers.set("Content-Type", "application/json");
  const response = await fetch(`${baseUrl}${path}`, {
    method,
    headers,
    body: body && JSON.stringify(body),
    signal: AbortSignal.timeout(20_000),
  });
  if (!response.ok) throw new ApiError(response.status);
  return response;
}
