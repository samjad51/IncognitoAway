/** Decrypts activity from the app, in the browser. Must match ActivityCrypto.kt and ActivityEntries.kt there. */

export type ActivityEntry = {
  type: "MultiMedia" | "Download" | "IncognitoTab";
  title: string;
  body: string;
  extras: string;
  /** Milliseconds since 1970. */
  at: number;
};

const IV_BYTES = 12;

/** Makes the key that decrypts entries. The device ID is the salt. Slow on purpose, to make passwords hard to guess. */
export async function deriveKey(password: string, deviceId: string, iterations: number): Promise<CryptoKey> {
  const secret = await crypto.subtle.importKey("raw", encodeText(password.normalize("NFC")), "PBKDF2", false, ["deriveKey"]);
  const params = { name: "PBKDF2", hash: "SHA-256", salt: encodeText(deviceId), iterations };
  return crypto.subtle.deriveKey(params, secret, { name: "AES-GCM", length: 256 }, false, ["decrypt"]);
}

/** Throws if the key or an ID is wrong, or the ciphertext was changed. */
export async function decryptEntry(key: CryptoKey, deviceId: string, entryId: string, ciphertext: string): Promise<ActivityEntry> {
  const bytes = fromBase64Url(ciphertext);
  const params = { name: "AES-GCM", iv: bytes.slice(0, IV_BYTES), additionalData: encodeText(`${deviceId}:${entryId}`) };
  const json = await crypto.subtle.decrypt(params, key, bytes.slice(IV_BYTES));
  return JSON.parse(new TextDecoder().decode(json)) as ActivityEntry;
}

function encodeText(text: string): Uint8Array<ArrayBuffer> {
  return new Uint8Array(new TextEncoder().encode(text));
}

function fromBase64Url(text: string): Uint8Array<ArrayBuffer> {
  return Uint8Array.from(atob(text.replace(/-/g, "+").replace(/_/g, "/")), (character) => character.charCodeAt(0));
}
