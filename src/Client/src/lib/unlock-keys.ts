/**
 * Public keys that verify unlock codes, served at /api/jwks. The Android app has the same key built in
 * (UnlockKeys.kt) for when it can't reach this site. Never put a private key ("d") here.
 */
export const UNLOCK_PUBLIC_KEYS = [
  {
    kty: "EC",
    x: "Ff1vQ3JevhLe-uHHm32C2FaXE0AfNKajCnDeuL0s2AY",
    y: "Meir794GGVk17ZX7298pFWp-WC42s8y-tlFag3yd8RI",
    crv: "P-256",
    kid: "BUxn4YPKD23u5hw_",
    alg: "ES256",
    use: "sig",
  },
];
