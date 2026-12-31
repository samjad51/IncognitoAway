"use server";

import { redirect } from "next/navigation";
import { partnerAlerts } from "@/lib/partner-alerts";

export async function respondToAlerts(formData: FormData) {
  const token = formData.get("token");
  const answer = formData.get("answer");
  if (typeof token !== "string" || (answer !== "confirmed" && answer !== "stopped")) redirect("/partner-alerts");
  await partnerAlerts().respond(token, answer);
  redirect(`/partner-alerts?token=${encodeURIComponent(token)}`);
}
