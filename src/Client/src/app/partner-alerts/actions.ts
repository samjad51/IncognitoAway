"use server";

import { redirect } from "next/navigation";
import { respondToInvitation } from "@/lib/api";

export async function respondToAlerts(formData: FormData) {
  const token = formData.get("token");
  const answer = formData.get("answer");
  if (typeof token !== "string" || (answer !== "confirmed" && answer !== "stopped")) redirect("/partner-alerts");
  await respondToInvitation(token, answer);
  redirect(`/partner-alerts?token=${encodeURIComponent(token)}`);
}
