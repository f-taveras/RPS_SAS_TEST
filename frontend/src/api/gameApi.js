/**
 * gameApi.js — all HTTP calls to the Spring Boot backend.
 *
 * Using plain fetch() keeps this simple and interview-friendly.
 * All functions are async and return the parsed JSON response body.
 * Errors propagate as thrown Error objects so UI components can catch them.
 *
 * The base URL is empty ('/api/...') because Vite proxies those requests
 * to localhost:8080 in development.
 */

const BASE = '/api/game';

/** Helper: fetch + throw on non-OK responses */
async function request(url, options = {}) {
  const res = await fetch(url, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  });
  if (!res.ok) {
    const text = await res.text();
    throw new Error(`HTTP ${res.status}: ${text || res.statusText}`);
  }
  // 204 No Content or empty body → return null
  const text = await res.text();
  return text ? JSON.parse(text) : null;
}

/** Create a new game session. Returns GameSession. */
export function createSession(playerName) {
  return request(`${BASE}/create`, {
    method: 'POST',
    body: JSON.stringify({ playerName }),
  });
}

/** Join an existing session as player two. Returns updated GameSession. */
export function joinSession(sessionId, playerName) {
  return request(`${BASE}/${sessionId}/join`, {
    method: 'POST',
    body: JSON.stringify({ playerName }),
  });
}

/** Get current session state. Used for polling in multiplayer. */
export function getSessionState(sessionId) {
  return request(`${BASE}/${sessionId}/state`);
}

/**
 * Single-player move. Backend picks computer move server-side.
 * Returns updated GameSession with lastResult set.
 */
export function submitSinglePlayerMove(sessionId, move) {
  return request(`${BASE}/${sessionId}/single-player-move`, {
    method: 'POST',
    body: JSON.stringify({ move }),
  });
}

/**
 * Multiplayer move. Each player calls this independently.
 * Returns updated GameSession; lastResult is set once both moves are in.
 */
export function submitMove(sessionId, playerName, move) {
  return request(`${BASE}/${sessionId}/move`, {
    method: 'POST',
    body: JSON.stringify({ playerName, move }),
  });
}

/**
 * Marks this player as ready for the next round.
 * The server resets the round only once BOTH players have called this.
 * Returns the updated GameSession (round may or may not have reset yet).
 */
export function markReady(sessionId, playerName) {
  return request(`${BASE}/${sessionId}/ready`, {
    method: 'POST',
    body: JSON.stringify({ playerName }),
  });
}
