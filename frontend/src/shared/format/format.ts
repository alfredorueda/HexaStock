const LOCALE = 'en-US';
const MINUS = '\u2212';

const usd = new Intl.NumberFormat(LOCALE, { style: 'currency', currency: 'USD' });
const usdWhole = new Intl.NumberFormat(LOCALE, { style: 'currency', currency: 'USD', maximumFractionDigits: 0 });
const usdCompact = new Intl.NumberFormat(LOCALE, {
  style: 'currency',
  currency: 'USD',
  notation: 'compact',
  minimumFractionDigits: 0,
  maximumFractionDigits: 3,
});
const pct = new Intl.NumberFormat(LOCALE, { style: 'percent', minimumFractionDigits: 1, maximumFractionDigits: 1 });
const plain = new Intl.NumberFormat(LOCALE);

const withMinus = (text: string) => text.replace('-', MINUS);
const signOf = (value: number) => (value > 0 ? '+' : value < 0 ? MINUS : '');

/** Adding cents as floating-point numbers leaves dust such as 0.30000000000000004; this removes it. */
export const cents = (value: number) => Math.round((value + Number.EPSILON) * 100) / 100;

export const money = (value: number) => withMinus(usd.format(cents(value)));
export const signedMoney = (value: number) => {
  const rounded = cents(value);
  return signOf(rounded) + usd.format(Math.abs(rounded));
};
/**
 * For axes: $2.50, $500, $20K or $1.02M. The largest mark and the step choose one style for the whole axis, so that
 * every mark is exact and no two look the same.
 */
export const axisMoney = (value: number, largest: number, step: number) => {
  // Thousands are short only with one decimal at most: $20.5K, but $20,250.
  const short = largest >= 1_000_000 || (largest >= 10_000 && step % 100 === 0);
  if (short) return withMinus(value === 0 ? '$0' : usdCompact.format(value));
  return withMinus((step % 1 === 0 ? usdWhole : usd).format(value));
};

export const percent = (ratio: number) => withMinus(pct.format(ratio));
export const signedPercent = (ratio: number) => {
  const rounded = Math.round(ratio * 1000) / 1000;
  return signOf(rounded) + pct.format(Math.abs(rounded));
};

export const number = (value: number) => withMinus(plain.format(value));
export const shares = (count: number) => `${number(count)} ${count === 1 ? 'share' : 'shares'}`;

const dateFormat = new Intl.DateTimeFormat(LOCALE, { day: 'numeric', month: 'short', year: 'numeric' });
const dayFormat = new Intl.DateTimeFormat(LOCALE, { day: 'numeric', month: 'short' });
const monthFormat = new Intl.DateTimeFormat(LOCALE, { month: 'short', year: 'numeric' });
const timeFormat = new Intl.DateTimeFormat(LOCALE, { hour: '2-digit', minute: '2-digit', hourCycle: 'h23' });
const clockFormat = new Intl.DateTimeFormat(LOCALE, {
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
  hourCycle: 'h23',
});

export const date = (value: string | number | Date) => dateFormat.format(new Date(value));
export const axisDay = (value: number) => dayFormat.format(value);
export const axisMonth = (value: number) => monthFormat.format(value);
export const time = (value: string | number | Date) => timeFormat.format(new Date(value));
/** The hours between two moments: "10:00", or "Jan 2, 10:00" when they are on different days. */
export const axisHour = (from: string | number, to: string | number) =>
  date(from) === date(to) ? time : (value: number | Date) => `${dayFormat.format(value)}, ${time(value)}`;
export const clock = (value: string | number | Date) => clockFormat.format(new Date(value));
export const dateTime = (value: string | number | Date) => `${date(value)}, ${time(value)}`;

export const greeting = (now: Date) =>
  now.getHours() < 12 ? 'Good morning' : now.getHours() < 18 ? 'Good afternoon' : 'Good evening';
