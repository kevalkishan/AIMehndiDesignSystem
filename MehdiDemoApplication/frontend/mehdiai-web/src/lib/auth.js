const TOKEN_KEY = "mehdiai_token";
const USER_KEY = "mehdiai_user";
const GUEST_TOKEN_KEY = "mehdiai_guest_token";
const GUEST_ID_KEY = "mehdiai_guest_id";
const GUEST_EXPIRES_AT_KEY = "mehdiai_guest_expires_at";

export function saveAuthSession(token, user) {
  localStorage.setItem(TOKEN_KEY, token);
  localStorage.setItem(USER_KEY, JSON.stringify(user ?? {}));
}

export function clearAuthSession() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
}

export function getStoredToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function getStoredUser() {
  const value = localStorage.getItem(USER_KEY);
  if (!value) {
    return null;
  }
  try {
    return JSON.parse(value);
  } catch {
    return null;
  }
}

export function saveGuestSession(token, guestId) {
  if (!token) {
    return;
  }
  localStorage.setItem(GUEST_TOKEN_KEY, token);
  if (guestId) {
    localStorage.setItem(GUEST_ID_KEY, guestId);
  }
}

export function clearGuestSession() {
  localStorage.removeItem(GUEST_TOKEN_KEY);
  localStorage.removeItem(GUEST_ID_KEY);
  localStorage.removeItem(GUEST_EXPIRES_AT_KEY);
}

export function getStoredGuestToken() {
  return localStorage.getItem(GUEST_TOKEN_KEY);
}

export function getStoredGuestId() {
  return localStorage.getItem(GUEST_ID_KEY);
}

export function saveGuestExpiration(expiresAt) {
  if (!expiresAt) {
    localStorage.removeItem(GUEST_EXPIRES_AT_KEY);
    return;
  }
  localStorage.setItem(GUEST_EXPIRES_AT_KEY, expiresAt);
}

export function getStoredGuestExpiration() {
  return localStorage.getItem(GUEST_EXPIRES_AT_KEY);
}

function decodeJwtPayload(token) {
  const parts = token?.split(".");
  if (!parts || parts.length < 2) {
    return null;
  }

  try {
    const base64 = parts[1].replace(/-/g, "+").replace(/_/g, "/");
    const padded = base64 + "=".repeat((4 - (base64.length % 4)) % 4);
    return JSON.parse(atob(padded));
  } catch {
    return null;
  }
}

export function isGuestTokenExpired(token) {
  if (!token) {
    return true;
  }

  const payload = decodeJwtPayload(token);
  if (payload && typeof payload.exp === "number") {
    return Date.now() >= payload.exp * 1000;
  }

  const storedExpiration = getStoredGuestExpiration();
  if (!storedExpiration) {
    return true;
  }

  const expirationTime = Date.parse(storedExpiration);
  if (Number.isNaN(expirationTime)) {
    return true;
  }

  return Date.now() >= expirationTime;
}
