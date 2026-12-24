import type { ClosingValue } from '@/api/types';
import { cents } from '@/shared/format/format';
import { type Position, isOpen } from './valuation';

/** The past of several portfolios added up day by day. One that did not exist yet adds nothing. */
export function historyOfAll(histories: ClosingValue[][]): ClosingValue[] {
  const started = histories.filter((history) => history.length > 0);
  // They were asked for one by one, perhaps around midnight. A day that one of them lacks would be a false fall.
  const end = started.map((history) => history.at(-1)?.date ?? '').sort()[0] ?? '';
  const days = new Map<string, ClosingValue>();
  for (const { date, value, netDeposits } of started.flat()) {
    if (date > end) continue;
    const day = days.get(date);
    days.set(date, {
      date,
      value: cents((day?.value ?? 0) + value),
      netDeposits: cents((day?.netDeposits ?? 0) + netDeposits),
    });
  }
  return [...days.values()].sort((a, b) => a.date.localeCompare(b.date));
}

export type Stock = { ticker: string; value: number; ratio: number };

const LARGEST = 14;

/** The shares of every portfolio joined by stock, largest first, with what each has gained on its cost. */
export function stocksOfAll(positions: Position[]): Stock[] {
  const stocks = new Map<string, { value: number; cost: number }>();
  for (const { ticker, value, cost } of positions.filter(isOpen)) {
    const stock = stocks.get(ticker) ?? { value: 0, cost: 0 };
    stocks.set(ticker, { value: stock.value + value, cost: stock.cost + cost });
  }
  const all = [...stocks]
    .map(([ticker, stock]) => ({ ticker, ...stock }))
    .sort((a, b) => b.value - a.value || a.ticker.localeCompare(b.ticker));
  const tail = all.splice(all.length > LARGEST ? LARGEST - 1 : LARGEST);
  if (tail.length > 0) {
    const sum = (of: 'value' | 'cost') => tail.reduce((total, stock) => total + stock[of], 0);
    all.push({ ticker: 'Other', value: sum('value'), cost: sum('cost') });
  }
  return all.map(({ ticker, value, cost }) => ({
    ticker,
    value: cents(value),
    ratio: cost === 0 ? 0 : (value - cost) / cost,
  }));
}
