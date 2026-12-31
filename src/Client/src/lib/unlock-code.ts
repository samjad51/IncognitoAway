import { importJWK, SignJWT, type JWK } from "jose";
import { SITE } from "@/content/site";
import { UNLOCK_PUBLIC_KEYS } from "./unlock-keys";

// The Android app checks all of these (PartnerToken.kt), so change them together.
const AUDIENCE = "incognito-away-unlock";
const PARTNER_CLAIM = "accountability-partner";
const VALID_FOR = "24h";

/** The address in the form the app compares, or null if it isn't one. Must match PartnerToken.normaliseEmail in the app. */
export function normaliseEmail(value: unknown): string | null {
  if (typeof value !== "string") return null;
  const email = value.trim().toLowerCase();
  return email.length <= 254 && /^[^\s@"\\<>,;]+@[^\s@"\\<>,;]+\.[^\s@"\\<>,;]+$/.test(email) ? email : null;
}

/** A signed code that unlocks any phone with this accountability partner for the next 24 hours. */
export async function createUnlockCode(partnerEmail: string): Promise<string> {
  const jwk = privateKey();
  return new SignJWT({ [PARTNER_CLAIM]: partnerEmail })
    .setProtectedHeader({ alg: "ES256", typ: "JWT", kid: jwk.kid })
    .setIssuer(SITE.url)
    .setAudience(AUDIENCE)
    .setIssuedAt()
    .setExpirationTime(VALID_FOR)
    .sign(await importJWK(jwk, "ES256"));
}

function privateKey(): JWK {
  const value = process.env.UNLOCK_CODE_PRIVATE_JWK;
  if (!value) throw new Error("UNLOCK_CODE_PRIVATE_JWK isn't set");
  let jwk: JWK;
  try {
    jwk = JSON.parse(value);
  } catch {
    throw new Error("UNLOCK_CODE_PRIVATE_JWK isn't valid JSON"); // the parser's own message can quote the key
  }
  // Otherwise partners would be sent codes that no phone accepts.
  if (!UNLOCK_PUBLIC_KEYS.some((key) => key.kid === jwk.kid && key.x === jwk.x && key.y === jwk.y)) {
    throw new Error("UNLOCK_CODE_PRIVATE_JWK doesn't match a key in unlock-keys.ts");
  }
  return jwk;
}
