import type { Holding, Transaction, TransactionType } from '@/api/types';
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
  unrealized: number;
  unrealizedRatio: number;
  realized: number;
};

export type Valuation = {
  total: number;
  cash: number;
  holdingsValue: number;
  invested: number;
  unrealized: number;
  unrealizedRatio: number;
  realized: number;
  /** Total value minus gains: the money put in, less the money taken out. */
  netDeposits: number;
};

const ratio = (part: number, whole: number) => (whole === 0 ? 0 : part / whole);
const sum = (values: number[]) => cents(values.reduce((total, value) => total + value, 0));

export function toPosition(holding: Holding): Position {
  const value = cents(holding.remaining * holding.currentPrice);
  // The server computes the unrealized gain from the lots that remain, so value − gain is their real cost.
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
    unrealized: holding.unrealizedGain,
    unrealizedRatio: ratio(holding.unrealizedGain, cost),
    realized: holding.realizedGain,
  };
}

export function valuate(cash: number, positions: Position[]): Valuation {
  const holdingsValue = sum(positions.map((p) => p.value));
  const invested = sum(positions.map((p) => p.cost));
  const unrealized = sum(positions.map((p) => p.unrealized));
  const realized = sum(positions.map((p) => p.realized));
  const total = cents(cash + holdingsValue);
  return {
    total,
    cash,
    holdingsValue,
    invested,
    unrealized,
    unrealizedRatio: ratio(unrealized, invested),
    realized,
    netDeposits: cents(total - unrealized - realized),
  };
}

/** Several portfolios seen as one. */
export const summarize = (all: Valuation[]) => ({
  total: sum(all.map((v) => v.total)),
  netDeposits: sum(all.map((v) => v.netDeposits)),
});

export const isOpen = (position: Position) => position.shares > 0;
/** Also true when the sales brought no gain and no loss. */
export const hasSales = (position: Position) => position.sharesBought > position.shares;

/** How the cash changed: money in is positive, money out is negative. */
export const cashEffect = (t: Transaction) =>
  t.type === 'DEPOSIT' || t.type === 'SALE' ? t.totalAmount : -t.totalAmount;

/**
 * Whether three answers of the API belong together: the movements must give exactly this cash and these shares.
 * They come one by one, and when prices fail after an order, new cash with old shares would make a wrong total.
 */
export function agree(cash: number, holdings: Holding[], transactions: Transaction[]): boolean {
  const tickers = new Set(transactions.flatMap((t) => t.ticker ?? []));
  const count = (type: TransactionType, ticker: string) =>
    transactions.filter((t) => t.type === type && t.ticker === ticker).reduce((total, t) => total + t.quantity, 0);
  return (
    cents(cash) === sum(transactions.map(cashEffect)) &&
    holdings.length === tickers.size &&
    holdings.every(
      ({ ticker, quantity, remaining }) =>
        count('PURCHASE', ticker) === quantity && count('SALE', ticker) === quantity - remaining,
    )
  );
}

/**
 * Gives every stock a color slot by the order of its first purchase. The slot never changes
 * afterwards: selling a stock or filtering a list does not repaint the others.
 */
export function colorSlots(transactions: Transaction[]): Map<string, number> {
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

/** Allocation of the total value: the stocks in color order, a tail folded into "Other", and cash. */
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
