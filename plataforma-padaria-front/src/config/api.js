const configuredUrl = import.meta.env.VITE_API_URL || "http://localhost:8080/api";
export const API_URL = configuredUrl.replace(/\/+$/, "");

export class ApiError extends Error {
  constructor(message, status, details = {}) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.details = details;
  }
}

export async function apiRequest(path, options = {}) {
  const token = localStorage.getItem("gava.auth.token");
  const headers = new Headers(options.headers || {});
  if (options.body !== undefined && !(options.body instanceof FormData)) {
    headers.set("Content-Type", "application/json");
  }
  if (token) headers.set("Authorization", `Bearer ${token}`);

  let response;
  try {
    response = await fetch(`${API_URL}${path.startsWith("/") ? path : `/${path}`}`, {
      ...options,
      headers,
    });
  } catch {
    throw new ApiError("Não foi possível conectar ao servidor. Confira se o backend está em execução.", 0);
  }

  const contentType = response.headers.get("content-type") || "";
  const payload = contentType.includes("application/json")
    ? await response.json().catch(() => null)
    : await response.text().catch(() => "");

  if (response.status === 401 && token) {
    window.dispatchEvent(new Event("gava:unauthorized"));
  }

  if (!response.ok) {
    const fieldErrors = payload?.campos ? Object.values(payload.campos).join(" ") : "";
    const message = payload?.mensagem || payload?.message || fieldErrors || (typeof payload === "string" && payload) || `Erro na requisição (${response.status}).`;
    throw new ApiError(message, response.status, payload?.campos || {});
  }
  return payload;
}

export const api = {
  get: (path) => apiRequest(path),
  post: (path, body) => apiRequest(path, { method: "POST", body: JSON.stringify(body) }),
  put: (path, body) => apiRequest(path, { method: "PUT", body: JSON.stringify(body) }),
  patch: (path, body) => apiRequest(path, { method: "PATCH", body: JSON.stringify(body) }),
  delete: (path) => apiRequest(path, { method: "DELETE" }),
};
