import type { Mail } from "../mailer.ts";
import type { PartnerEvent } from "./events.ts";

type Recipient = { to: string; name: string; link: string };

export function confirmationEmail({ to, name, link }: Recipient): Mail {
  return build(to, `${name} wants you as their accountability partner`, [
    `${name} uses Incognito Away to block adult content on a phone, and entered your address as their accountability partner.`,
    "If you agree, we'll email you when protection on the phone stops working or is turned off, or when the app stops checking in.",
    "If you don't know them or don't want this, ignore this email. You won't get alerts unless you accept.",
  ], { label: "Accept or decline", link });
}

export function eventsEmail({ to, name, link }: Recipient, events: PartnerEvent[], utcOffsetMinutes: number): Mail {
  const lines = [...events].sort((a, b) => a.at - b.at).map((event) => `${localTime(event.at, utcOffsetMinutes)}: ${event.description}`);
  return build(to, `Protection update for ${name}'s phone`, [
    `This happened on ${name}'s phone:`,
    lines,
    "Times are from the phone's time zone.",
  ], { label: "Stop these emails", link });
}

export function silenceEmail({ to, name, link }: Recipient, silentHours: number): Mail {
  return build(to, `${name}'s phone has stopped checking in`, [
    `Incognito Away on ${name}'s phone hasn't checked in for ${silentHours === 1 ? "an hour" : `${silentHours} hours`}.`,
    "The app may have been uninstalled or stopped. The phone could also be switched off, offline or saving battery, so ask them before assuming anything.",
    "We won't email you about this again unless the phone checks in and then stops.",
  ], { label: "Stop these emails", link });
}

/** Sent to a partner who's been removed or replaced. */
export function removedEmail(to: string, name: string): Mail {
  return build(to, `You're no longer ${name}'s accountability partner`, [
    `Your address was removed or replaced in Incognito Away on ${name}'s phone.`,
    "You won't get any more alerts about it.",
  ]);
}

function build(to: string, subject: string, body: (string | string[])[], action?: { label: string; link: string }): Mail {
  const text = body.map((part) => (Array.isArray(part) ? part.map((line) => `- ${line}`).join("\n") : part));
  const html = body.map((part) =>
    Array.isArray(part) ? `<ul>${part.map((line) => `<li>${escape(line)}</li>`).join("")}</ul>` : `<p>${escape(part)}</p>`);
  if (action) {
    text.push(`${action.label}:\n${action.link}`);
    html.push(`<p><a href="${escape(action.link)}">${escape(action.label)}</a></p>`);
  }
  return {
    to,
    subject,
    text: `${text.join("\n\n")}\n`,
    html: `<div style="font-family:sans-serif;font-size:16px;line-height:1.5;max-width:560px">${html.join("")}</div>`,
  };
}

function localTime(at: number, utcOffsetMinutes: number): string {
  return new Intl.DateTimeFormat("en-AU", { dateStyle: "medium", timeStyle: "short", timeZone: "UTC" })
    .format(at + utcOffsetMinutes * 60_000);
}

function escape(text: string): string {
  return text.replace(/[&<>"']/g, (c) => `&#${c.charCodeAt(0)};`);
}
