"use server";

import { sendUnlockCode } from "@/lib/send-unlock-code";
import { createUnlockCode, normaliseEmail } from "@/lib/unlock-code";

export type RequestState = { status: "idle" | "sent" | "error"; email: string; message?: string };

/** Never return the code: only the accountability partner should see it. */
export async function requestUnlockCode(_previous: RequestState, formData: FormData): Promise<RequestState> {
  const input = formData.get("email");
  const entered = typeof input === "string" ? input.slice(0, 254) : "";
  const email = normaliseEmail(input);
  if (!email) return { status: "error", email: entered, message: "Enter a full email address, such as name@example.com." };

  try {
    await sendUnlockCode(email, await createUnlockCode(email));
  } catch (error) {
    console.error("[unlock-code] Couldn't send a code:", error);
    return { status: "error", email: entered, message: "We couldn’t send the code. Please try again later." };
  }
  return { status: "sent", email };
}
