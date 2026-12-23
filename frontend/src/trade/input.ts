/** Reads an amount of money as typed: "1,250.50" is 1250.5. Returns null when it is not an amount. */
export function parseAmount(text: string): number | null {
  const clean = text.replace(/[\s,$]/g, '');
  if (!/^\d+(\.\d{1,2})?$/.test(clean)) return null;
  const value = Number(clean);
  return value > 0 ? value : null;
}

/** The API takes whole shares only. */
export function parseShares(text: string): number | null {
  if (!/^\d{1,9}$/.test(text.trim())) return null;
  const value = Number(text);
  return value > 0 ? value : null;
}
