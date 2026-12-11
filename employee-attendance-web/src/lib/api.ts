export const API_BASE_URL = process.env.NEXT_PUBLIC_API_URL || "/api";

export interface UserSession {
  token: string;
  refreshToken: string;
  userId: string;
  username: string;
  fullName: string;
  permissions: string[];
}

export function getStoredSession(): UserSession | null {
  if (typeof window === "undefined") return null;
  const raw = localStorage.getItem("attendance_user_session");
  if (!raw) return null;
  try {
    return JSON.parse(raw);
  } catch {
    return null;
  }
}

export function saveSession(session: UserSession): void {
  if (typeof window === "undefined") return;
  localStorage.setItem("attendance_user_session", JSON.stringify(session));
}

export function clearSession(): void {
  if (typeof window === "undefined") return;
  localStorage.removeItem("attendance_user_session");
}

export async function apiRequest<T>(
  endpoint: string,
  options: RequestInit = {}
): Promise<T> {
  const session = getStoredSession();
  const headers = new Headers(options.headers || {});

  headers.set("Content-Type", "application/json");
  headers.set("Accept", "application/json");

  if (session?.token) {
    headers.set("Authorization", `Bearer ${session.token}`);
  }

  const res = await fetch(`${API_BASE_URL}${endpoint}`, {
    ...options,
    headers,
  });

  const data = await res.json().catch(() => null);

  if (!res.ok) {
    const errorMsg = data?.message || data?.error || `Request failed with status ${res.status}`;
    throw new Error(errorMsg);
  }

  return data?.data ?? data;
}

export async function submitQrScan(token: string, action: "preview" | "confirm" = "confirm") {
  return apiRequest("/attendance/scan", {
    method: "POST",
    body: JSON.stringify({ token, action }),
  });
}
