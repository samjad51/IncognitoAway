// Creates the key pair that signs accountability partner unlock codes.
// The private key goes into .env.local and is never printed. The public key is printed, to add to
// src/lib/unlock-keys.ts and the Android app's UnlockKeys.kt. See "Unlock code keys" in README.md.
import { existsSync, readFileSync, writeFileSync } from "node:fs";
import { calculateJwkThumbprint, exportJWK, generateKeyPair } from "jose";

const FILE = new URL("../.env.local", import.meta.url);
const NAME = "UNLOCK_CODE_PRIVATE_JWK";

const current = existsSync(FILE) ? readFileSync(FILE, "utf8") : "";
if (new RegExp(`^${NAME}=`, "m").test(current)) {
  console.error(`${NAME} is already in .env.local. Back it up and remove it first: codes signed by a new key won't work until the key is published.`);
  process.exit(1);
}

const { publicKey, privateKey } = await generateKeyPair("ES256", { extractable: true });
const publicJwk = await exportJWK(publicKey);
const kid = (await calculateJwkThumbprint(publicJwk)).slice(0, 16);
const privateJwk = { ...(await exportJWK(privateKey)), kid };

const separator = current && !current.endsWith("\n") ? "\n" : "";
writeFileSync(FILE, `${current}${separator}${NAME}='${JSON.stringify(privateJwk)}'\n`, { mode: 0o600 });
console.log(JSON.stringify({ ...publicJwk, kid, alg: "ES256", use: "sig" }, null, 2));
