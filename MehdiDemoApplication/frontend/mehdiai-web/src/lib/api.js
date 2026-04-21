import {
  clearGuestSession,
  getStoredGuestToken,
  isGuestTokenExpired,
  saveGuestExpiration,
  saveGuestSession
} from "./auth";

const runtimeConfig = globalThis.__MEHDIAPP_CONFIG__ ?? {};
const API_BASE_URL = (runtimeConfig.API_BASE_URL ?? import.meta.env.VITE_API_BASE_URL ?? "").replace(/\/$/, "");
const LOGIN_ENDPOINT = runtimeConfig.LOGIN_ENDPOINT ?? import.meta.env.VITE_LOGIN_ENDPOINT ?? "/api/auth/login";
const REGISTER_ENDPOINT = runtimeConfig.REGISTER_ENDPOINT ?? import.meta.env.VITE_REGISTER_ENDPOINT ?? "/api/auth/register";
const GUEST_SESSION_ENDPOINT = "/api/auth/guest/session";
const OPTIONS_ENDPOINT = "/api/public/options";
const PUBLIC_PLANS_ENDPOINT = "/api/public/plans";
const GUEST_ORDER_ENDPOINT = "/api/public/payments/guest/order";
const PAYMENT_CONFIRM_ENDPOINT = "/api/public/payments/confirm";
const GUEST_GENERATE_ENDPOINT = "/api/public/generate/guest";
const USER_GENERATE_ENDPOINT = "/api/user/generate";
const USER_HISTORY_ENDPOINT = "/api/user/history";
const USER_PROFILE_ENDPOINT = "/api/user/me";
const USER_SUBSCRIPTION_ORDER_ENDPOINT = "/api/user/payments/subscription/order";
const USER_PAYMENT_CONFIRM_ENDPOINT = "/api/user/payments/confirm";

async function parseResponse(response) {
  const contentType = response.headers.get("content-type") || "";
  const isJson = contentType.includes("application/json");
  const payload = isJson ? await response.json() : await response.text();

  if (!response.ok) {
    const message =
      (typeof payload === "object" && (payload.message || payload.error)) ||
      (typeof payload === "string" && payload) ||
      `Request failed with status ${response.status}`;
    throw new Error(message);
  }
  return payload;
}

function withAuth(token, headers = {}) {
  if (!token) {
    return headers;
  }
  return {
    ...headers,
    Authorization: `Bearer ${token}`,
    "X-Auth-Token": token
  };
}

function withGuestToken(guestToken, headers = {}) {
  if (!guestToken) {
    return headers;
  }
  return {
    ...headers,
    Authorization: `Bearer ${guestToken}`,
    "X-Guest-Token": guestToken
  };
}

async function ensureGuestToken() {
  const existingToken = getStoredGuestToken();
  if (existingToken && !isGuestTokenExpired(existingToken)) {
    return existingToken;
  }

  clearGuestSession();
  const response = await fetch(`${API_BASE_URL}${GUEST_SESSION_ENDPOINT}`, {
    method: "POST"
  });
  const payload = await parseResponse(response);
  saveGuestSession(payload.token, payload.guestId);
  saveGuestExpiration(payload.expiresAt ?? null);
  return payload.token;
}

function normalizeImageUrl(response) {
  if (!response) {
    return "";
  }
  if (response.imageUrl) {
    return response.imageUrl;
  }
  if (response.url) {
    return response.url;
  }
  if (response.imageBase64) {
    return `data:image/png;base64,${response.imageBase64}`;
  }
  return "";
}

export const api = {
  async login(payload) {
    const response = await fetch(`${API_BASE_URL}${LOGIN_ENDPOINT}`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json"
      },
      body: JSON.stringify(payload)
    });
    return parseResponse(response);
  },

  async register(payload) {
    const response = await fetch(`${API_BASE_URL}${REGISTER_ENDPOINT}`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json"
      },
      body: JSON.stringify(payload)
    });
    return parseResponse(response);
  },

  async getDesignOptions() {
    const response = await fetch(`${API_BASE_URL}${OPTIONS_ENDPOINT}`, {
      method: "GET"
    });
    return parseResponse(response);
  },

  async getPublicPlans() {
    const response = await fetch(`${API_BASE_URL}${PUBLIC_PLANS_ENDPOINT}`, {
      method: "GET"
    });
    return parseResponse(response);
  },

  async createGuestOrder(quantity = 1) {
    const guestToken = await ensureGuestToken();
    const response = await fetch(`${API_BASE_URL}${GUEST_ORDER_ENDPOINT}`, {
      method: "POST",
      headers: withGuestToken(guestToken, {
        "Content-Type": "application/json"
      }),
      body: JSON.stringify({ quantity })
    });
    return parseResponse(response);
  },

  async createSubscriptionOrder(planCode, token) {
    const response = await fetch(`${API_BASE_URL}${USER_SUBSCRIPTION_ORDER_ENDPOINT}`, {
      method: "POST",
      headers: withAuth(token, {
        "Content-Type": "application/json"
      }),
      body: JSON.stringify({ planCode })
    });
    return parseResponse(response);
  },

  async confirmPayment({ orderRef, razorpayPaymentId, razorpaySignature = null, guestToken = null }) {
    const resolvedGuestToken = guestToken || (await ensureGuestToken());
    const payload = { orderRef, razorpayPaymentId };
    if (razorpaySignature) {
      payload.razorpaySignature = razorpaySignature;
    }
    const response = await fetch(`${API_BASE_URL}${PAYMENT_CONFIRM_ENDPOINT}`, {
      method: "POST",
      headers: withGuestToken(resolvedGuestToken, {
        "Content-Type": "application/json"
      }),
      body: JSON.stringify(payload)
    });
    return parseResponse(response);
  },

  async confirmUserPayment(token, { orderRef, razorpayPaymentId, razorpaySignature = null }) {
    const payload = { orderRef, razorpayPaymentId };
    if (razorpaySignature) {
      payload.razorpaySignature = razorpaySignature;
    }
    const response = await fetch(`${API_BASE_URL}${USER_PAYMENT_CONFIRM_ENDPOINT}`, {
      method: "POST",
      headers: withAuth(token, {
        "Content-Type": "application/json"
      }),
      body: JSON.stringify(payload)
    });
    return parseResponse(response);
  },

  async generateGuestImage({ prompt, style, area, complexity }, guestToken) {
    const resolvedGuestToken = guestToken || (await ensureGuestToken());
    const response = await fetch(`${API_BASE_URL}${GUEST_GENERATE_ENDPOINT}`, {
      method: "POST",
      headers: withGuestToken(resolvedGuestToken, {
        "Content-Type": "application/json"
      }),
      body: JSON.stringify({
        prompt: prompt || "",
        style: style || "",
        area: area || "",
        complexity: complexity || ""
      })
    });
    const payload = await parseResponse(response);
    return {
      ...payload,
      imageUrl: normalizeImageUrl(payload)
    };
  },

  async generateUserImage({ prompt, style, area, complexity }, token) {
    const response = await fetch(`${API_BASE_URL}${USER_GENERATE_ENDPOINT}`, {
      method: "POST",
      headers: withAuth(token, {
        "Content-Type": "application/json"
      }),
      body: JSON.stringify({
        prompt: prompt || "",
        style: style || "",
        area: area || "",
        complexity: complexity || ""
      })
    });
    const payload = await parseResponse(response);
    return {
      ...payload,
      imageUrl: normalizeImageUrl(payload)
    };
  },

  async getUserHistory(token) {
    const response = await fetch(`${API_BASE_URL}${USER_HISTORY_ENDPOINT}`, {
      method: "GET",
      headers: withAuth(token)
    });
    return parseResponse(response);
  },

  async getProfile(token) {
    const response = await fetch(`${API_BASE_URL}${USER_PROFILE_ENDPOINT}`, {
      method: "GET",
      headers: withAuth(token)
    });
    return parseResponse(response);
  }
};
