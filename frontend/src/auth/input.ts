/** The same minimum as the server, so that a short password is caught while typing. */
export const MIN_PASSWORD = 10;

/** Catches typing mistakes. The server has the last word. */
export const looksLikeEmail = (text: string) => /^[^\s@]+@[^\s@.]+(\.[^\s@.]+)+$/.test(text.trim());
