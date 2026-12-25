import axios from "axios";
import { toast } from "react-toastify";
import { attachIdempotencyKey, shouldRetry, retryDelayMs } from "./idempotency";
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || "";


const ApiClient = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true
});

ApiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem("token");

  // ❗ Skip token for auth APIs
  if (token && !config.url.includes("/auth")) {
    config.headers.Authorization = `Bearer ${token}`;
  }

  // Create-style POSTs get an Idempotency-Key so they can be retried safely
  return attachIdempotencyKey(config);
});

// RESPONSE INTERCEPTOR → handle expired token
ApiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    // Expired/invalid session -> back to login. Not for the login/signup calls themselves:
    // a wrong password there must show an error, not reload the page.
    if (error.response && error.response.status === 401 && !(error.config?.url || "").includes("/auth/")) {
      localStorage.removeItem("token");
      window.location.href = "/login";
    }

    // Safe retry: only requests that carry an Idempotency-Key are retried, with the SAME key,
    // so the server returns the first result instead of creating a duplicate.
    if (shouldRetry(error)) {
      const config = error.config;
      config.__retryCount = (config.__retryCount || 0) + 1;
      return new Promise((resolve) => setTimeout(resolve, retryDelayMs(error))).then(() =>
        ApiClient(config)
      );
    }

    // Backend circuit breaker / fallback answered: show its message once (toastId dedupes)
    if (error.response && error.response.status === 503) {
      const data = error.response.data;
      const message =
        (data && typeof data === "object" && data.message) ||
        "Service temporarily unavailable. Please try again shortly.";
      toast.warning(message, { toastId: "service-unavailable" });
    }

    return Promise.reject(error);

  }

);

export default ApiClient;
