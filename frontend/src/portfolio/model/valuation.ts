import type { Holding, Transaction } from '@/api/types';
import { cents } from '@/shared/format/format';

/** A holding with the figures a person asks about, all derived from what the API returns. */
export type Position = {
  ticker: string;
  shares: number;
  sharesBought: number;
  averagePrice: number;
  price: number;
  value: number;
  /** What the shares still held cost, lot by lot (FIFO), not shares × average price. */
  cost: number;
  unrealised: number;
  unrealisedRatio: number;
  realised: number;
};

export type Valuation = {
  total: number;
  cash: number;
  holdingsValue: number;
  invested: number;
  unrealised: number;
  unrealisedRatio: number;
  realised: number;
  /** Total value minus gains: the money put in, less the money taken out. */
  netDeposits: number;
};

const ratio = (part: number, whole: number) => (whole === 0 ? 0 : part / whole);
const sum = (values: number[]) => cents(values.reduce((total, value) => total + value, 0));

export function toPosition(holding: Holding): Position {
  const value = cents(holding.remaining * holding.currentPrice);
  // The server computes the unrealised gain from the lots that remain, so value − gain is their real cost.
  // averagePurchasePrice covers every share ever bought, sold ones included, and would give another figure.
  const cost = cents(value - holding.unrealizedGain);
  return {
    ticker: holding.ticker,
    shares: holding.remaining,
    sharesBought: holding.quantity,
    averagePrice: holding.averagePurchasePrice,
    price: holding.currentPrice,
    value,
    cost,
    unrealised: holding.unrealizedGain,
    unrealisedRatio: ratio(holding.unrealizedGain, cost),
    realised: holding.realizedGain,
  };
}

export function valuate(cash: number, positions: Position[]): Valuation {
  const holdingsValue = sum(positions.map((p) => p.value));
  const invested = sum(positions.map((p) => p.cost));
  const unrealised = sum(positions.map((p) => p.unrealised));
  const realised = sum(positions.map((p) => p.realised));
  const total = cents(cash + holdingsValue);
  return {
    total,
    cash,
    holdingsValue,
    invested,
    unrealised,
    unrealisedRatio: ratio(unrealised, invested),
    realised,
    netDeposits: cents(total - unrealised - realised),
  };
}

/** Several portfolios seen as one. */
export const summarise = (all: Valuation[]) => ({
  total: sum(all.map((v) => v.total)),
  cash: sum(all.map((v) => v.cash)),
  unrealised: sum(all.map((v) => v.unrealised)),
  realised: sum(all.map((v) => v.realised)),
});

export const isOpen = (position: Position) => position.shares > 0;

/**
 * Gives every stock a colour slot by the order of its first purchase. The slot never changes
 * afterwards: selling a stock or filtering a list does not repaint the others.
 */
export function colourSlots(transactions: Transaction[]): Map<string, number> {
  const slots = new Map<string, number>();
  for (const transaction of byDate(transactions)) {
    if (transaction.ticker && !slots.has(transaction.ticker)) slots.set(transaction.ticker, slots.size + 1);
  }
  return slots;
}

/** The API does not promise an order, so every reader of the history sorts it. */
export const byDate = (transactions: Transaction[]) =>
  [...transactions].sort((a, b) => a.createdAt.localeCompare(b.createdAt));

export type Slice = { name: string; value: number; share: number; slot: number | 'cash' | 'other' };

const MAX_SLICES = 7;

/** Allocation of the total value: the stocks in colour order, a tail folded into "Other", and cash. */
export function allocation(positions: Position[], cash: number, slots: Map<string, number>): Slice[] {
  const open = positions.filter(isOpen);
  const total = cents(cash + sum(open.map((p) => p.value)));
  if (total === 0) return [];

  const largest = new Set(
    [...open]
      .sort((a, b) => b.value - a.value)
      .slice(0, open.length > MAX_SLICES ? MAX_SLICES - 1 : MAX_SLICES)
      .map((p) => p.ticker),
  );
  const slotOf = (ticker: string) => slots.get(ticker) ?? 99;
  const slices: Slice[] = open
    .filter((p) => largest.has(p.ticker))
    .sort((a, b) => slotOf(a.ticker) - slotOf(b.ticker))
    .map((p) => ({ name: p.ticker, value: p.value, share: p.value / total, slot: slotOf(p.ticker) }));

  const rest = sum(open.filter((p) => !largest.has(p.ticker)).map((p) => p.value));
  if (rest > 0) slices.push({ name: 'Other', value: rest, share: rest / total, slot: 'other' });
  if (cash > 0) slices.push({ name: 'Cash', value: cash, share: cash / total, slot: 'cash' });
  return slices;
}
