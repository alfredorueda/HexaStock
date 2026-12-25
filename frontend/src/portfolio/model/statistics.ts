import type { Transaction } from '@/api/types';
import { axisDay, axisHour, cents } from '@/shared/format/format';
import { byDate } from './valuation';

/*
 * Every figure here comes from the recorded transactions: money that moved and gains that were
 * realized. What the shares were worth on a day needs past prices: see valueHistory.ts.
 */

const HOUR = 3_600_000;
const DAY = 24 * HOUR;

export type Period = 'all' | '12m' | '90d' | '30d';

export const PERIODS: { value: Period; label: string }[] = [
  { value: 'all', label: 'All time' },
  { value: '12m', label: '12 months' },
  { value: '90d', label: '90 days' },
  { value: '30d', label: '30 days' },
];

const PERIOD_DAYS: Record<Exclude<Period, 'all'>, number> = { '12m': 365, '90d': 90, '30d': 30 };

export function periodStart(period: Period, now: Date): Date | null {
  return period === 'all' ? null : new Date(now.getTime() - PERIOD_DAYS[period] * DAY);
}

export const within = (transactions: Transaction[], from: Date | null) =>
  from === null ? transactions : transactions.filter((t) => new Date(t.createdAt) >= from);

// ── Realized profit ─────────────────────────────────────────────────────────

export type Sale = {
  id: string;
  ticker: string;
  date: string;
  quantity: number;
  proceeds: number;
  cost: number;
  profit: number;
  ratio: number;
};

export function sales(transactions: Transaction[]): Sale[] {
  return byDate(transactions)
    .filter((t) => t.type === 'SALE')
    .map((t) => {
      const cost = cents(t.totalAmount - t.profit);
      return {
        id: t.id,
        ticker: t.ticker ?? '',
        date: t.createdAt,
        quantity: t.quantity,
        proceeds: t.totalAmount,
        cost,
        profit: t.profit,
        ratio: cost === 0 ? 0 : t.profit / cost,
      };
    });
}

export type SalesSummary = {
  count: number;
  realized: number;
  winners: number;
  winRate: number;
  average: number;
  best: Sale | null;
  worst: Sale | null;
};

export function summarize(all: Sale[]): SalesSummary {
  const realized = cents(all.reduce((total, sale) => total + sale.profit, 0));
  const winners = all.filter((sale) => sale.profit > 0).length;
  const ranked = [...all].sort((a, b) => b.profit - a.profit);
  return {
    count: all.length,
    realized,
    winners,
    winRate: all.length === 0 ? 0 : winners / all.length,
    average: all.length === 0 ? 0 : cents(realized / all.length),
    best: ranked[0] ?? null,
    worst: ranked.at(-1) ?? null,
  };
}

// ── Time buckets ────────────────────────────────────────────────────────────

export type Bucket = 'hour' | 'day' | 'month';

/** Months are the natural unit, but a history of two days in one single bar would say nothing. */
export function bucketFor(transactions: Transaction[]): Bucket {
  const times = transactions.map((t) => new Date(t.createdAt).getTime());
  if (times.length === 0) return 'month';
  const span = Math.max(...times) - Math.min(...times);
  if (span <= 2 * DAY) return 'hour';
  if (span <= 45 * DAY) return 'day';
  return 'month';
}

export function bucketStart(moment: Date, bucket: Bucket): Date {
  const start = new Date(moment);
  start.setMinutes(0, 0, 0);
  if (bucket === 'month') start.setDate(1);
  if (bucket !== 'hour') start.setHours(0);
  return start;
}

function nextBucket(start: Date, bucket: Bucket): Date {
  const next = new Date(start);
  if (bucket === 'hour') next.setTime(next.getTime() + HOUR);
  if (bucket === 'day') next.setDate(next.getDate() + 1);
  if (bucket === 'month') next.setMonth(next.getMonth() + 1);
  // Where summer time starts at midnight, that day starts at 01:00, but the next one does not.
  return bucket === 'hour' ? next : bucketStart(next, bucket);
}

const monthFormat = new Intl.DateTimeFormat('en-US', { month: 'short', year: '2-digit' });

export type FlowPoint = {
  start: number;
  label: string;
  deposits: number;
  /** Negative, so that it is drawn below the baseline. */
  withdrawals: number;
  net: number;
  profit: number;
  sales: number;
};

/** Deposits, withdrawals and realized profit per bucket. Buckets without movements stay, as zeros. */
export function flow(transactions: Transaction[], bucket: Bucket): FlowPoint[] {
  const ordered = byDate(transactions);
  const first = ordered[0];
  const last = ordered.at(-1);
  if (!first || !last) return [];

  const label = {
    hour: axisHour(first.createdAt, last.createdAt),
    day: axisDay,
    month: (at: number) => monthFormat.format(at),
  }[bucket];
  const points = new Map<number, FlowPoint>();
  const end = bucketStart(new Date(last.createdAt), bucket);
  for (let at = bucketStart(new Date(first.createdAt), bucket); at <= end; at = nextBucket(at, bucket)) {
    points.set(at.getTime(), {
      start: at.getTime(),
      label: label(at.getTime()),
      deposits: 0,
      withdrawals: 0,
      net: 0,
      profit: 0,
      sales: 0,
    });
  }
  for (const t of ordered) {
    const point = points.get(bucketStart(new Date(t.createdAt), bucket).getTime());
    if (!point) continue;
    if (t.type === 'DEPOSIT') point.deposits = cents(point.deposits + t.totalAmount);
    if (t.type === 'WITHDRAWAL') point.withdrawals = cents(point.withdrawals - t.totalAmount);
    if (t.type === 'SALE') {
      point.profit = cents(point.profit + t.profit);
      point.sales += 1;
    }
    point.net = cents(point.deposits + point.withdrawals);
  }
  return [...points.values()];
}

// ── Invested capital ────────────────────────────────────────────────────────

export type InvestedPoint = { at: number; invested: number };

/**
 * What the shares held cost, after each purchase or sale. A purchase adds its amount; a sale
 * removes the cost of the shares sold, which is what it brought in minus its profit.
 */
export function investedOverTime(transactions: Transaction[], from: Date | null, now: Date): InvestedPoint[] {
  const points: InvestedPoint[] = [];
  let invested = 0;
  let before = 0;
  for (const t of byDate(transactions)) {
    if (t.type === 'PURCHASE') invested = cents(invested + t.totalAmount);
    else if (t.type === 'SALE') invested = cents(invested - (t.totalAmount - t.profit));
    else continue;
    const at = new Date(t.createdAt).getTime();
    if (from && at < from.getTime()) before = invested;
    else points.push({ at, invested });
  }
  if (points.length === 0 && before === 0) return [];
  if (from) points.unshift({ at: from.getTime(), invested: before });
  // The server dates the movements, and its clock may be ahead of this one. A line must not go back in time.
  points.push({ at: Math.max(now.getTime(), points.at(-1)?.at ?? 0), invested });
  return points;
}
