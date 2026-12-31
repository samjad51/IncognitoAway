import assert from "node:assert/strict";
import { test } from "node:test";
import type { Mail } from "../mailer.ts";
import { parseEvents } from "./events.ts";
import { PartnerAlerts, RateLimited, type Sync } from "./service.ts";
import { MemoryStore } from "./store.ts";

const HOUR = 3_600_000;
const START = Date.UTC(2027, 0, 1);

function setup() {
  const state = { now: START, mails: [] as Mail[], failMail: false };
  const alerts = new PartnerAlerts({
    store: new MemoryStore(),
    siteUrl: "https://example.test",
    now: () => state.now,
    sendMail: async (mail) => {
      if (state.failMail) throw new Error("mail is down");
      state.mails.push(mail);
    },
  });
  const sync = (changes: Partial<Sync> = {}) =>
    alerts.sync({ token: "phone", partnerEmail: "a@example.com", name: "Alex", events: [], utcOffsetMinutes: 0, ip: "1.1.1.1", ...changes });
  const link = (index = state.mails.length - 1) => /token=(\S+)/.exec(state.mails[index].text)![1];
  const confirmed = async () => {
    await sync();
    await alerts.respond(link(), "confirmed");
    state.mails.length = 0;
  };
  return { state, alerts, sync, link, confirmed };
}

const event = (id: string, detail = "WEB_FILTER") => parseEvents([{ id, type: "PROTECTION_REDUCED", detail, at: START }]);

test("asks the partner once, and sends nothing until they accept", async () => {
  const { state, alerts, sync, link } = setup();
  assert.equal(await sync({ events: event("event-001") }), "pending");
  assert.equal(await sync({ events: event("event-002") }), "pending");
  assert.equal(state.mails.length, 1);
  assert.match(state.mails[0].subject, /Alex wants you/);
  assert.deepEqual(await alerts.lookup(link()), { name: "Alex", status: "pending" });
  await alerts.respond(link(), "confirmed");
  assert.equal(await sync(), "confirmed");
  assert.equal(state.mails.length, 1);
});

test("emails each event once", async () => {
  const { state, sync, confirmed } = setup();
  await confirmed();
  await Promise.all([sync({ events: event("event-001") }), sync({ events: event("event-001") })]);
  assert.equal(state.mails.length, 1);
  assert.match(state.mails[0].text, /web filter was turned off/);
});

test("a failed email is sent on the next try", async () => {
  const { state, sync, confirmed } = setup();
  await confirmed();
  state.failMail = true;
  await assert.rejects(sync({ events: event("event-001") }));
  state.failMail = false;
  await sync({ events: event("event-001") });
  assert.equal(state.mails.length, 1);
});

test("a failed confirmation is sent on the next try", async () => {
  const { state, sync } = setup();
  state.failMail = true;
  await assert.rejects(sync());
  state.failMail = false;
  await sync();
  assert.equal(state.mails.length, 1);
});

test("stopping ends all alerts until they're started again", async () => {
  const { state, alerts, sync, link } = setup();
  await sync();
  const token = link();
  await alerts.respond(token, "confirmed");
  await alerts.respond(token, "stopped");
  assert.equal(await sync({ events: event("event-001") }), "stopped");
  state.now += 25 * HOUR;
  await alerts.checkSilentPhones();
  assert.equal(state.mails.length, 1);
  await alerts.respond(token, "confirmed");
  await alerts.checkSilentPhones();
  assert.equal(state.mails.length, 2);
});

test("the old partner hears about the change, and gets the last events", async () => {
  const { state, alerts, sync, link } = setup();
  await sync();
  const oldLink = link();
  await alerts.respond(oldLink, "confirmed");
  state.mails.length = 0;
  assert.equal(await sync({ partnerEmail: "b@example.com", events: event("event-001") }), "pending");
  assert.deepEqual(state.mails.map((mail) => mail.to), ["a@example.com", "a@example.com", "b@example.com"]);
  assert.match(state.mails[1].subject, /no longer/);
  assert.equal(await alerts.respond(oldLink, "confirmed"), false);
});

test("the partner is told when they're removed", async () => {
  const { state, sync, confirmed } = setup();
  await confirmed();
  assert.equal(await sync({ partnerEmail: "", name: "" }), "none");
  assert.equal(await sync({ partnerEmail: "", name: "" }), "none");
  assert.equal(state.mails.length, 1);
  assert.match(state.mails[0].subject, /no longer/);
});

test("reports silence once at 24 hours, and again only after a check-in", async () => {
  const { state, alerts, sync, confirmed } = setup();
  await confirmed();
  state.now = START + 24 * HOUR - 60_000;
  await alerts.checkSilentPhones();
  assert.equal(state.mails.length, 0);
  state.now = START + 24 * HOUR;
  await Promise.all([alerts.checkSilentPhones(), alerts.checkSilentPhones()]);
  assert.equal(state.mails.length, 1);
  assert.match(state.mails[0].text, /24 hours/);
  await sync();
  state.now += 24 * HOUR;
  await alerts.checkSilentPhones();
  assert.equal(state.mails.length, 2);
});

test("limits confirmations per address and new partners per IP address", async () => {
  const { state, sync } = setup();
  for (let i = 0; i < 5; i++) await sync({ token: `phone${i}` });
  assert.equal(state.mails.length, 3);
  for (let i = 5; i < 30; i++) await sync({ token: `phone${i}`, partnerEmail: `p${i}@example.com` });
  await assert.rejects(sync({ token: "one more" }), RateLimited);
  state.now += 25 * HOUR;
  await sync({ token: "phone4" });
  assert.equal(state.mails.at(-1)!.to, "a@example.com");
});

test("skips events it doesn't know", () => {
  const known = { id: "event-001", type: "UNLOCK_CODE_CREATED", detail: "DELAY", at: START };
  const events = parseEvents([known, { ...known, type: "constructor" }, { ...known, detail: "toString" }, { ...known, at: "x" }, null, "hi"]);
  assert.equal(events.length, 1);
  assert.deepEqual(parseEvents("nope"), []);
});
