import { createTransport, type Transporter } from "nodemailer";

export type Mail = { to: string; subject: string; text: string; html: string };

let transport: Transporter | undefined;

/** Sends through SMTP_URL. In development that's the fake server started by `npm run mail`. */
export async function sendMail(mail: Mail): Promise<void> {
  const url = process.env.SMTP_URL;
  const from = process.env.MAIL_FROM;
  if (!url || !from) throw new Error("SMTP_URL and MAIL_FROM must be set to send email");
  transport ??= createTransport(url);
  await transport.sendMail({ from, ...mail });
}
