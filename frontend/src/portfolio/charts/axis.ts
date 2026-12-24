import { axisDay, axisHour, axisMoney, axisMonth, cents, clock } from '@/shared/format/format';

export type Axis = { ticks: number[]; format: (value: number) => string };

const TARGET_STEPS = 4;

/**
 * Round axis marks (1, 2, 2.5 or 5 times a power of ten) that cover the values. Zero is included,
 * as bars and filled areas need. Without it the axis fits a line, but never magnifies a change
 * smaller than 2 % until it looks like a cliff.
 */
export function niceAxis(values: number[], { zero = true } = {}): Axis {
  let min = Math.min(...values);
  let max = Math.max(...values);
  if (zero || values.length === 0) {
    min = Math.min(0, ...values);
    max = Math.max(0, ...values);
  } else {
    const missing = Math.max(0, Math.abs(max) * 0.02 - (max - min));
    min -= missing / 2;
    max += missing / 2;
  }
  const rough = (max - min || 1) / TARGET_STEPS;
  const power = 10 ** Math.floor(Math.log10(rough));
  const sizes = [1, 2, 2.5, 5, 10].map((n) => n * power);
  // There is no money between two cents, so no mark either.
  const step = sizes.find((size) => size >= rough && cents(size) === size) ?? 10 * power;
  const ticks: number[] = [];
  for (let i = Math.floor(min / step); i <= Math.ceil(max / step); i++) ticks.push(Number((i * step).toPrecision(12)));
  const largest = Math.max(...ticks.map(Math.abs));
  return { ticks, format: (value) => axisMoney(value, largest, step) };
}

const MINUTE = 60_000;
const DAY = 86_400_000;
const MOST_DATES = 6;

/** Days for up to two weeks, Mondays for some months, first days of a month for longer. At most six, evenly apart. */
export function dateAxis(from: number, to: number): Axis {
  const long = to - from > 120 * DAY;
  const apart = to - from > 14 * DAY ? 7 : 1;
  const next = new Date(from);
  if (long) next.setDate(1);
  else if (apart === 7) next.setDate(next.getDate() - ((next.getDay() + 6) % 7));
  const all: number[] = [];
  for (; next.getTime() <= to; long ? next.setMonth(next.getMonth() + 1) : next.setDate(next.getDate() + apart)) {
    if (next.getTime() >= from) all.push(next.getTime());
  }
  const every = Math.ceil(all.length / MOST_DATES);
  return { ticks: all.filter((_, i) => i % every === 0), format: long ? axisMonth : axisDay };
}

/** The most marks that fit beside one another on a wide screen. */
const MOST_LABELS = 12;

/** Marks at any moment of a period: the day, the time, or also the seconds, so that no two marks look the same. */
export function momentFormat(from: number, to: number): Axis['format'] {
  const apart = (to - from) / MOST_LABELS;
  if (apart >= DAY) return axisDay;
  return apart >= MINUTE ? axisHour(from, to) : clock;
}
