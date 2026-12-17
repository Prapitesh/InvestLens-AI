export async function api(
  path,
  { method = "GET", body, token, binary = false } = {},
) {
  const headers = { Accept: binary ? "application/pdf" : "application/json" };
  if (body !== undefined) headers["Content-Type"] = "application/json";
  if (token) headers.Authorization = "Bearer " + token;
  const response = await fetch("/api" + path, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (!response.ok) {
    const error = await response.json().catch(() => ({}));
    const failure = new Error(
      error.fields
        ? Object.entries(error.fields)
            .map(([k, v]) => k + ": " + v)
            .join("; ")
        : error.message || "Request failed (" + response.status + ")",
    );
    failure.status = response.status;
    if (token && response.status === 401) {
      window.dispatchEvent(
        new CustomEvent("investlens:session-rejected", { detail: token }),
      );
    }
    throw failure;
  }
  return response.status === 204
    ? null
    : binary
      ? response.blob()
      : response.json();
}
export const post = (path, body, token) =>
  api(path, { method: "POST", body, token });
export const money = (v) =>
  new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 0,
  }).format(Number(v || 0));
export const pct = (v) => (v == null ? "N/A" : Number(v).toFixed(2) + "%");
export const human = (v) =>
  v
    .replaceAll("_", " ")
    .toLowerCase()
    .replace(/^./, (x) => x.toUpperCase());
