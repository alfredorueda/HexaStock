import { historyOfAll, stocksOfAll } from './together';
import type { Position } from './valuation';

const day = (date: string, value: number, netDeposits: number) => ({ date, value, netDeposits });

describe('the past of several portfolios', () => {
  it('is added up by day, and one that starts later adds nothing before', () => {
    const long = [day('2026-01-01', 100, 100), day('2026-01-02', 110, 100), day('2026-01-03', 120.1, 100)];
    const late = [day('2026-01-02', 50, 50), day('2026-01-03', 49.2, 50)];
    expect(historyOfAll([late, [], long])).toEqual([
      day('2026-01-01', 100, 100),
      day('2026-01-02', 160, 150),
      day('2026-01-03', 169.3, 150),
    ]);
  });

  it('ends on the last day that every one has, so that nothing seems to fall', () => {
    const beforeMidnight = [day('2026-01-01', 100, 100)];
    const afterMidnight = [day('2026-01-01', 10, 10), day('2026-01-02', 11, 10)];
    expect(historyOfAll([beforeMidnight, afterMidnight])).toEqual([day('2026-01-01', 110, 110)]);
  });

  it('is empty when nothing has happened', () => {
    expect(historyOfAll([])).toEqual([]);
    expect(historyOfAll([[], []])).toEqual([]);
  });
});

describe('the stocks of several portfolios', () => {
  const held = (ticker: string, value: number, cost: number, shares = 1) =>
    ({ ticker, value, cost, shares }) as Position;

  it('are joined by name, with the gain on the whole cost', () => {
    expect(
      stocksOfAll([held('KO', 100, 80), held('AAPL', 300, 400), held('KO', 140, 120), held('F', 0, 0, 0)]),
    ).toEqual([
      { ticker: 'AAPL', value: 300, ratio: -0.25 },
      { ticker: 'KO', value: 240, ratio: 0.2 },
    ]);
  });

  it('keep the largest ones and join the rest', () => {
    const many = Array.from({ length: 20 }, (_, i) => held(`S${i}`, 100 - i, 100 - i));
    const stocks = stocksOfAll(many);
    expect(stocks).toHaveLength(14);
    expect(stocks.at(-1)).toEqual({ ticker: 'Other', value: 87 + 86 + 85 + 84 + 83 + 82 + 81, ratio: 0 });
  });
});
