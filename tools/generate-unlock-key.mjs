// Creates the key pair that signs accountability partner unlock codes.
// The private key goes into the API's user secrets and is never printed. The public key is printed, to add to
// UnlockPublicKeys.cs and the Android app's UnlockKeys.kt. See "Unlock code keys" in src/Api/README.md.
import { execFileSync } from "node:child_process";
import { createHash, generateKeyPairSync } from "node:crypto";
import { fileURLToPath } from "node:url";

const PROJECT = fileURLToPath(new URL("../src/Api", import.meta.url));
const NAME = "UnlockCodeOptions:PrivateKeyJwk";
const secrets = (args, input) => execFileSync("dotnet", ["user-secrets", ...args, "--project", PROJECT], { input, encoding: "utf8" });

if (secrets(["list"]).includes(`${NAME} =`)) {
  console.error(`${NAME} is already set. Back it up and remove it first: codes signed by a new key won't work until the key is published.`);
  process.exit(1);
}

const { privateKey } = generateKeyPairSync("ec", { namedCurve: "P-256" });
const { kty, crv, x, y, d } = privateKey.export({ format: "jwk" });
// RFC 7638 thumbprint, shortened.
const kid = createHash("sha256").update(JSON.stringify({ crv, kty, x, y })).digest("base64url").slice(0, 16);

secrets(["set"], JSON.stringify({ [NAME]: JSON.stringify({ kty, crv, x, y, d, kid }) }));
console.log(JSON.stringify({ kid, x, y }, null, 2));
