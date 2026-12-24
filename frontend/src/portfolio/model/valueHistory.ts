import type { ClosingValue } from '@/api/types';
import { cents } from '@/shared/format/format';

/** What the portfolio was worth on a day, and the money put in until then (deposits minus withdrawals). */
export type ValuePoint = { at: number; value: number; netDeposits: number };

/** With a time, "2026-01-02" is read as local. Alone it would be UTC, and the day before in America. */
const dayStart = (date: string) => new Date(`${date}T00:00`).getTime();

/**
 * The days that have closed, and today with the value the rest of the page shows at this moment,
 * so that the end of the line and the total can never disagree.
 */
export function valueOverTime(
  history: ClosingValue[],
  now: Date,
  current: { total: number; netDeposits: number },
): ValuePoint[] {
  const today = new Date(now).setHours(0, 0, 0, 0);
  const closed = history
    .map(({ date, value, netDeposits }) => ({ at: dayStart(date), value, netDeposits }))
    .filter((point) => point.at < today);
  return [...closed, { at: today, value: current.total, netDeposits: current.netDeposits }];
}

export const gainOf = (point: ValuePoint) => cents(point.value - point.netDeposits);

/** The points of a period and what was gained in it. Money moved in or out is not a gain. */
export function inPeriod(points: ValuePoint[], from: Date | null) {
  const shown = from ? points.filter((point) => point.at >= from.getTime()) : points;
  const before = points[points.length - shown.length - 1];
  const last = points.at(-1);
  return { shown, gain: last ? cents(gainOf(last) - (before ? gainOf(before) : 0)) : 0 };
}
