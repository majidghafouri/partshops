import nodemailer from "nodemailer";

type SmtpConfig = {
  host: string;
  port: number;
  secure: boolean;
  from: string;
  auth?: { user: string; pass: string };
};

type ResendConfig = {
  apiKey: string;
  from: string;
};

type EmailPayload = {
  to: string;
  subject: string;
  text: string;
  html: string;
};

function getSmtpConfig(): SmtpConfig | null {
  const host = process.env.SMTP_HOST;
  const from = process.env.SMTP_FROM;
  if (!host || !from) return null;

  const user = process.env.SMTP_USER;
  const pass = process.env.SMTP_PASS;
  const port = Number(process.env.SMTP_PORT ?? 587);

  return {
    host,
    port,
    secure: process.env.SMTP_SECURE === "true" || port === 465,
    from,
    auth: user && pass ? { user, pass } : undefined,
  };
}

function getResendConfig(): ResendConfig | null {
  const apiKey = process.env.RESEND_API_KEY;
  const from = process.env.RESEND_FROM ?? process.env.SMTP_FROM;
  if (!apiKey || !from) return null;
  return { apiKey, from };
}

export function isEmailConfigured(): boolean {
  return getResendConfig() !== null || getSmtpConfig() !== null;
}

async function sendViaResend(config: ResendConfig, payload: EmailPayload): Promise<void> {
  const response = await fetch("https://api.resend.com/emails", {
    method: "POST",
    headers: {
      Authorization: `Bearer ${config.apiKey}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      from: config.from,
      to: payload.to,
      subject: payload.subject,
      text: payload.text,
      html: payload.html,
    }),
    cache: "no-store",
  });

  if (!response.ok) {
    let detail = "";
    try {
      const body = (await response.json()) as { message?: string; error?: string };
      detail = body.message ?? body.error ?? "";
    } catch {
      detail = await response.text();
    }
    throw new Error(`Resend ${response.status}${detail ? `: ${detail}` : ""}`);
  }
}

async function sendViaSmtp(config: SmtpConfig, payload: EmailPayload): Promise<void> {
  const transporter = nodemailer.createTransport({
    host: config.host,
    port: config.port,
    secure: config.secure,
    auth: config.auth,
    connectionTimeout: 10000,
    greetingTimeout: 10000,
    socketTimeout: 15000,
  });

  await transporter.sendMail({
    from: config.from,
    to: payload.to,
    subject: payload.subject,
    text: payload.text,
    html: payload.html,
  });
}

export async function sendOtpEmail(email: string, code: string): Promise<void> {
  const resendConfig = getResendConfig();
  const smtpConfig = getSmtpConfig();

  if (!resendConfig && !smtpConfig) {
    throw new Error("سرویس ایمیل پیکربندی نشده است");
  }

  const payload: EmailPayload = {
    to: email,
    subject: "کد ورود به پارت شاپ",
    text: `کد ورود شما به پارت شاپ: ${code}\nاین کد تا ۵ دقیقه معتبر است.`,
    html: `
      <div dir="rtl" style="font-family:Tahoma,Arial,sans-serif;background:#0a0a0f;padding:32px">
        <div style="max-width:480px;margin:0 auto;background:#18181b;border:1px solid #27272a;border-radius:16px;padding:28px;color:#e4e4e7">
          <h1 style="margin:0 0 8px;font-size:20px;color:#f97316">پارت شاپ</h1>
          <p style="margin:0 0 20px;font-size:14px;color:#a1a1aa">کد یکبار مصرف ورود شما:</p>
          <div style="font-size:32px;font-weight:bold;letter-spacing:8px;color:#f97316;text-align:center;padding:16px 0">${code}</div>
          <p style="margin:20px 0 0;font-size:12px;color:#71717a">این کد تا ۵ دقیقه معتبر است. اگر این درخواست را شما نداده‌اید، این ایمیل را نادیده بگیرید.</p>
        </div>
      </div>
    `,
  };

  if (resendConfig) {
    try {
      await sendViaResend(resendConfig, payload);
      return;
    } catch (error) {
      if (!smtpConfig) throw error;
      console.error("Resend delivery failed, falling back to SMTP:", (error as Error).message);
    }
  }

  if (smtpConfig) {
    await sendViaSmtp(smtpConfig, payload);
  }
}
