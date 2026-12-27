const KEY = 'stockflow-session';

// sessionStorage is cleared when the browser tab closes.
export function getSession() {
  return JSON.parse(sessionStorage.getItem(KEY));
}

export function saveSession(session) {
  sessionStorage.setItem(KEY, JSON.stringify(session));
}

export function clearSession() {
  sessionStorage.removeItem(KEY);
}
