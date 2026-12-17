const PREFIX = "investlens.tab.v1.";
const SESSION = "session";
const WORKSPACE = "workspace";
const PANELS = ["historical", "evidence", "resilience"];

function read(key) {
  try {
    return JSON.parse(sessionStorage.getItem(PREFIX + key));
  } catch {
    return null;
  }
}

function write(key, value) {
  try {
    sessionStorage.setItem(PREFIX + key, JSON.stringify(value));
  } catch {
    // Storage may be disabled or full; the current in-memory session still works.
  }
}

function remove(key) {
  try {
    sessionStorage.removeItem(PREFIX + key);
  } catch {
    // Storage can be disabled by browser settings.
  }
}

export function clearTabSession() {
  [SESSION, WORKSPACE, ...PANELS].forEach(remove);
}

export function readTabSession() {
  const saved = read(SESSION);
  if (
    !saved ||
    typeof saved.username !== "string" ||
    typeof saved.token !== "string" ||
    !/^[A-Za-z0-9_-]{43}$/.test(saved.token) ||
    !Number.isFinite(Date.parse(saved.expiresAt)) ||
    Date.parse(saved.expiresAt) <= Date.now()
  ) {
    clearTabSession();
    return null;
  }
  return saved;
}

export function saveTabSession(session) {
  if (read(SESSION)?.token !== session.token) {
    clearTabSession();
  }
  write(SESSION, {
    username: session.username,
    token: session.token,
    expiresAt: session.expiresAt,
  });
}

function readScoped(key, token, scope) {
  const saved = read(key);
  return saved?.token === token && saved?.scope === scope ? saved.value : null;
}

function writeScoped(key, token, scope, value) {
  // Do not recreate financial data after sign-out or session expiration.
  if (readTabSession()?.token === token) {
    write(key, { token, scope, value });
  }
}

export const readWorkspace = (token) =>
  readScoped(WORKSPACE, token, "dashboard");
export const saveWorkspace = (token, value) =>
  writeScoped(WORKSPACE, token, "dashboard", value);
export const readPanel = (panel, token, scope = "") =>
  readScoped(panel, token, scope);
export const savePanel = (panel, token, scope, value) =>
  writeScoped(panel, token, scope, value);
