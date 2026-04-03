import axios from "axios";

const api = axios.create({
  baseURL: "http://localhost:8080/api",
  // Fail fast instead of hanging forever (helps when backend is down or SMTP blocks a transaction unexpectedly).
  timeout: 15000
});

api.interceptors.request.use((config) => {
  // Never attach stale tokens to auth endpoints (prevents weird login/register failures).
  const url = String(config.url || "");
  const isAuthEndpoint = url.startsWith("/auth/") || url === "/auth/login" || url === "/auth/register";

  const auth = JSON.parse(localStorage.getItem("librario-auth") || "null");
  if (!isAuthEndpoint && auth?.token) {
    config.headers.Authorization = `Bearer ${auth.token}`;
  }
  return config;
});

export default api;
