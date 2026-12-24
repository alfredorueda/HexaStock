/**
 * Reads an amount of money as typed. A comma before three digits separates thousands, as in "1,250.50". Any other
 * comma is the decimal mark of many countries: "99,50" is 99.5. Returns null when it is not an amount, or when it has
 * more than twelve digits before the point: a number so large may lose its cents.
 */
export function parseAmount(text: string): number | null {
  const typed = text.replace(/[\s$]/g, '');
  const hasThousands = /^[1-9]\d{0,2}(,\d{3})+(\.\d{1,2})?$/.test(typed);
  const clean = hasThousands ? typed.replaceAll(',', '') : typed.replace(',', '.');
  if (!/^\d{1,12}(\.\d{1,2})?$/.test(clean)) return null;
  const value = Number(clean);
  return value > 0 ? value : null;
}

/** The API takes whole shares only. */
export function parseShares(text: string): number | null {
  if (!/^\d{1,9}$/.test(text.trim())) return null;
  const value = Number(text);
  return value > 0 ? value : null;
}
