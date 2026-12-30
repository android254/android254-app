export type ServiceAccount = { project_id: string; client_email: string; private_key: string };

export type Push = {
  id: string;
  type: string;
  title: string;
  body: string;
  target: unknown;
  expires_at: string | null;
};

export type SendResult = "SENT" | "DEAD_TOKEN" | "FAILED";

const tokenUrl = "https://oauth2.googleapis.com/token";
const scope = "https://www.googleapis.com/auth/firebase.messaging";

function base64Url(bytes: Uint8Array): string {
  return btoa(String.fromCharCode(...bytes)).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

const encodeJson = (value: unknown) => base64Url(new TextEncoder().encode(JSON.stringify(value)));

async function signingKey(pem: string): Promise<CryptoKey> {
  const der = Uint8Array.from(atob(pem.replace(/-----[^-]+-----|\s/g, "")), (it) => it.charCodeAt(0));
  return await crypto.subtle.importKey("pkcs8", der, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"]);
}

export async function firebaseAccessToken(account: ServiceAccount): Promise<string> {
  const now = Math.floor(Date.now() / 1000);
  const claims = { iss: account.client_email, scope, aud: tokenUrl, iat: now, exp: now + 3600 };
  const unsigned = `${encodeJson({ alg: "RS256", typ: "JWT" })}.${encodeJson(claims)}`;
  const signature = await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5",
    await signingKey(account.private_key),
    new TextEncoder().encode(unsigned),
  );
  const response = await fetch(tokenUrl, {
    method: "POST",
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion: `${unsigned}.${base64Url(new Uint8Array(signature))}`,
    }),
  });
  if (!response.ok) {
    await response.body?.cancel();
    throw new Error(`Firebase sign-in failed with ${response.status}.`);
  }
  return (await response.json()).access_token;
}

type FirebaseError = {
  error?: { details?: { errorCode?: string; fieldViolations?: { field?: string }[] }[] };
};

function isDeadToken(body: FirebaseError): boolean {
  const details = body.error?.details ?? [];
  return details.some((it) =>
    it.errorCode === "UNREGISTERED" ||
    it.errorCode === "SENDER_ID_MISMATCH" ||
    it.fieldViolations?.some((violation) => violation.field === "message.token")
  );
}

function timeToLive(expiresAt: string | null): { ttl?: string } {
  if (!expiresAt) {
    return {};
  }
  const seconds = Math.floor((Date.parse(expiresAt) - Date.now()) / 1000);
  return { ttl: `${Math.max(seconds, 0)}s` };
}

// Firebase shows a push with a `notification` itself, without buttons. The app shows a time alert, because its buttons
// answer it.
export function pushMessage(token: string, push: Push) {
  const data = { notificationId: push.id, type: push.type, target: JSON.stringify(push.target) };
  const android = { priority: "HIGH", ...timeToLive(push.expires_at) };
  if (push.type === "TIME_ALERT") {
    return { token, data: { ...data, title: push.title, body: push.body }, android };
  }
  return {
    token,
    notification: { title: push.title, body: push.body },
    data,
    // The tag makes a push that is sent twice replace itself instead of showing twice.
    android: { ...android, notification: { channel_id: "events", tag: push.id } },
  };
}

export async function sendPush(projectId: string, accessToken: string, token: string, push: Push): Promise<SendResult> {
  try {
    const response = await fetch(`https://fcm.googleapis.com/v1/projects/${projectId}/messages:send`, {
      method: "POST",
      headers: { Authorization: `Bearer ${accessToken}`, "Content-Type": "application/json" },
      body: JSON.stringify({ message: pushMessage(token, push) }),
    });
    if (response.ok) {
      await response.body?.cancel();
      return "SENT";
    }
    const body = await response.json().catch(() => ({}));
    if (isDeadToken(body)) {
      return "DEAD_TOKEN";
    }
    console.error(`Firebase refused a push with ${response.status}.`);
    return "FAILED";
  } catch (error) {
    console.error("Firebase could not be reached.", error instanceof Error ? error.name : "");
    return "FAILED";
  }
}
