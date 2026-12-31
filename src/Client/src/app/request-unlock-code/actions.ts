"use server";

import { ApiError, sendUnlockCode } from "@/lib/api";

export type RequestState = { status: "idle" | "sent" | "error"; email: string; message?: string };

export async function requestUnlockCode(_previous: RequestState, formData: FormData): Promise<RequestState> {
  const input = formData.get("email");
  const email = typeof input === "string" ? input.trim().slice(0, 254) : "";

  try {
    await sendUnlockCode(email);
  } catch (error) {
    return { status: "error", email, message: explain(error) };
  }
  return { status: "sent", email };
}

function explain(error: unknown): string {
  if (error instanceof ApiError && error.status === 400) return "Enter a full email address, such as name@example.com.";
  if (error instanceof ApiError && error.status === 429) {
    return "We’ve already sent several codes to that address today. Ask your partner to check their email, or try again tomorrow.";
  }
  console.error("[unlock-code] Couldn't send a code:", error);
  return "We couldn’t send the code. Please try again later.";
}
