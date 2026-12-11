import { SignJWT, jwtVerify } from "jose";
import { NextRequest } from "next/server";

function getJwtKey(): Uint8Array {
  const secret = process.env.JWT_SECRET;
  if (!secret) {
    throw new Error("JWT_SECRET is not configured");
  }
  const decoded = Buffer.from(secret, "base64");
  if (decoded.length >= 32) {
    return new Uint8Array(decoded);
  }
  const buf = Buffer.alloc(32);
  Buffer.from(secret, "utf8").copy(buf, 0, 0, 32);
  return new Uint8Array(buf);
}

function getQrSigningKey(): Uint8Array {
  const secret = process.env.QR_SIGNING_SECRET;
  if (!secret) {
    throw new Error("QR_SIGNING_SECRET is not configured");
  }
  const buf = Buffer.alloc(32);
  Buffer.from(secret, "utf8").copy(buf, 0, 0, 32);
  return new Uint8Array(buf);
}

export async function signAccessToken(userId: string, username: string): Promise<string> {
  return new SignJWT({ username, type: "ACCESS" })
    .setProtectedHeader({ alg: "HS256" })
    .setSubject(userId)
    .setIssuedAt()
    .setExpirationTime("15m")
    .sign(getJwtKey());
}

export async function signRefreshToken(userId: string): Promise<string> {
  return new SignJWT({ type: "REFRESH" })
    .setProtectedHeader({ alg: "HS256" })
    .setSubject(userId)
    .setIssuedAt()
    .setExpirationTime("7d")
    .sign(getJwtKey());
}

export async function authenticateRequest(req: NextRequest): Promise<{ userId: string; username: string } | null> {
  const authHeader = req.headers.get("authorization") || "";
  if (!authHeader.startsWith("Bearer ")) {
    return null;
  }
  const token = authHeader.slice(7).trim();
  if (!token) return null;
  try {
    const { payload } = await jwtVerify(token, getJwtKey());
    if (!payload.sub) return null;
    return {
      userId: String(payload.sub),
      username: String(payload.username || ""),
    };
  } catch {
    return null;
  }
}

export async function verifyQrJwt(token: string): Promise<{ sessionId: string; nonce: string; mode: string }> {
  const { payload } = await jwtVerify(token, getQrSigningKey());
  const sessionId = payload.sessionId ? String(payload.sessionId) : "";
  const nonce = payload.nonce ? String(payload.nonce) : "";
  const mode = payload.mode ? String(payload.mode).toUpperCase() : "AUTO";
  if (!sessionId || !nonce) {
    throw new Error("Invalid QR token payload");
  }
  return { sessionId, nonce, mode };
}
