export async function register() {
  if (process.env.NEXT_RUNTIME === "nodejs") {
    const { startSilenceChecks } = await import("./lib/partner-alerts");
    startSilenceChecks();
  }
}
