const LOCALE = 'en-US';
const MINUS = '\u2212';

const usd = new Intl.NumberFormat(LOCALE, { style: 'currency', currency: 'USD' });
const usdWhole = new Intl.NumberFormat(LOCALE, { style: 'currency', currency: 'USD', maximumFractionDigits: 0 });
const usdCompact = new Intl.NumberFormat(LOCALE, {
  style: 'currency',
  currency: 'USD',
  notation: 'compact',
  maximumFractionDigits: 1,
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
/** For axes: $0, $2.50, $500, and $20K once the axis reaches ten thousand. One style for the whole axis. */
export const axisMoney = (value: number, largest: number, step = largest) => {
  // The short style has one decimal, so it would write $20,250 and $20,300 in the same way.
  if (largest >= 10_000 && step % 100 === 0) return withMinus(value === 0 ? '$0' : usdCompact.format(value));
  return withMinus((largest < 10 ? usd : usdWhole).format(value));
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
export const clock = (value: string | number | Date) => clockFormat.format(new Date(value));
export const dateTime = (value: string | number | Date) => `${date(value)}, ${time(value)}`;

export const greeting = (now: Date) =>
  now.getHours() < 12 ? 'Good morning' : now.getHours() < 18 ? 'Good afternoon' : 'Good evening';
