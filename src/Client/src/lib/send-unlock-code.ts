/**
 * Sends the code to the accountability partner.
 *
 * TODO: send an email, and rate limit requests at the same time so the form can't be used to flood someone's
 * inbox. Until then the code is only logged. Logged codes work, so anyone who can read the logs can use them.
 */
export async function sendUnlockCode(partnerEmail: string, code: string): Promise<void> {
  console.log(`[unlock-code] To: ${partnerEmail}\n${code}`);
}
