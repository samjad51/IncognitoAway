// Creates a key pair that signs the API's tokens, including accountability partner unlock codes.
// The private key is added to the end of tokenSigningOptions:signingKeys in the API's user secrets and is never printed.
// The public key is printed. See "Signing keys" in src/Api/README.md.
import { execFileSync } from "node:child_process";
import { createHash, generateKeyPairSync } from "node:crypto";
import { fileURLToPath } from "node:url";

const PROJECT = fileURLToPath(new URL("../src/Api", import.meta.url));
const NAME = "tokenSigningOptions:signingKeys";
const secrets = (args, input) => execFileSync("dotnet", ["user-secrets", ...args, "--project", PROJECT], { input, encoding: "utf8" });

const saved = secrets(["list"]).match(new RegExp(`^${NAME} = (.*)$`, "im"))?.[1];
const parsed = saved ? JSON.parse(saved) : [];
const keys = Array.isArray(parsed) ? parsed : parsed.keys;

const { privateKey } = generateKeyPairSync("ec", { namedCurve: "P-256" });
const { kty, crv, x, y, d } = privateKey.export({ format: "jwk" });
// RFC 7638 thumbprint, shortened.
const kid = createHash("sha256").update(JSON.stringify({ crv, kty, x, y })).digest("base64url").slice(0, 16);

const all = [...keys, { kty, crv, x, y, d, kid }];
secrets(["set"], JSON.stringify({ [NAME]: JSON.stringify(all) }));
console.log(JSON.stringify({ kid, x, y }, null, 2));
