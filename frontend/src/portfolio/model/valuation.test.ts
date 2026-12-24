import type { Holding } from '@/api/types';
import { deposit, purchase, sale, withdrawal } from '@/test/transactions';
import { agree, allocation, colorSlots, hasSales, toPosition, valuate } from './valuation';

const holding = (ticker: string, over: Partial<Holding> = {}): Holding => ({
  ticker,
  quantity: 10,
  remaining: 10,
  averagePurchasePrice: 100,
  currentPrice: 120,
  unrealizedGain: 200,
  realizedGain: 0,
  ...over,
});

describe('a position', () => {
  it('takes its cost from the lots that remain, not from the average price', () => {
    // Bought 10 at $100 and 10 at $200 (average $150); FIFO sold the ten cheap ones.
    const position = toPosition(
      holding('AAPL', {
        quantity: 20,
        remaining: 10,
        averagePurchasePrice: 150,
        currentPrice: 210,
        unrealizedGain: 100,
        realizedGain: 500,
      }),
    );
    expect(position.value).toBe(2100);
    expect(position.cost).toBe(2000);
    expect(position.unrealizedRatio).toBeCloseTo(0.05);
  });

  it('has no gain ratio once everything is sold', () => {
    const position = toPosition(holding('AAPL', { remaining: 0, unrealizedGain: 0, realizedGain: 50 }));
    expect(position).toMatchObject({ value: 0, cost: 0, unrealizedRatio: 0, realized: 50 });
  });
});

it('knows that there were sales, also when they brought no gain', () => {
  expect(hasSales(toPosition(holding('AAPL')))).toBe(false);
  expect(hasSales(toPosition(holding('AAPL', { remaining: 4, realizedGain: 0 })))).toBe(true);
});

describe('the valuation', () => {
  it('adds up: total = net deposits + realized + unrealized', () => {
    // Deposit 5,000, withdraw 500, buy 10 at 100, buy 10 at 200, sell 10 at 150, price now 210.
    const cash = 5000 - 500 - 1000 - 2000 + 1500;
    const position = toPosition(
      holding('AAPL', { quantity: 20, remaining: 10, currentPrice: 210, unrealizedGain: 100, realizedGain: 500 }),
    );
    const result = valuate(cash, [position]);
    expect(result).toMatchObject({ total: 5100, invested: 2000, unrealized: 100, realized: 500, netDeposits: 4500 });
  });

  it('does not accumulate floating-point dust', () => {
    const tenths = Array.from({ length: 3 }, (_, i) =>
      toPosition(holding(`T${i}`, { remaining: 1, currentPrice: 0.1, unrealizedGain: 0 })),
    );
    expect(valuate(0, tenths).total).toBe(0.3);
  });
});

describe('three answers of the API', () => {
  const before = [deposit('2026-01-01T09:00:00', 2000), purchase('2026-01-02T09:00:00', 'AAPL', 10, 100)];
  const after = [...before, purchase('2026-01-03T09:00:00', 'AAPL', 3, 120)];
  const old = [holding('AAPL')];

  it('agree when the movements give this cash and these shares', () => {
    expect(agree(1000, old, before)).toBe(true);
    expect(agree(640, [holding('AAPL', { quantity: 13, remaining: 13 })], after)).toBe(true);
    expect(agree(0, [], [])).toBe(true);
  });

  it('do not agree when one of them is older than the others', () => {
    expect(agree(640, old, after)).toBe(false);
    expect(agree(1000, old, after)).toBe(false);
    expect(agree(640, old, before)).toBe(false);
    expect(agree(640, [], after)).toBe(false);
  });

  it('do not agree when shares were bought and sold again in the meantime', () => {
    const again = [...after, sale('2026-01-04T09:00:00', 'AAPL', 3, 120, 60)];
    expect(agree(1000, old, again)).toBe(false);
    expect(agree(1000, [holding('AAPL', { quantity: 13, remaining: 10 })], again)).toBe(true);
  });

  it('still agree after a deposit, which changes no shares', () => {
    expect(agree(1500, old, [...before, deposit('2026-01-03T09:00:00', 500)])).toBe(true);
  });
});

describe('color slots', () => {
  it('follow the first purchase and ignore the order the server answers in', () => {
    const history = [
      sale('2026-03-01T10:00:00', 'AAPL', 1, 1, 0),
      purchase('2026-02-01T10:00:00', 'KO', 1, 1),
      deposit('2026-01-01T09:00:00', 10),
      purchase('2026-01-01T10:00:00', 'AAPL', 1, 1),
      withdrawal('2026-04-01T10:00:00', 1),
    ];
    expect([...colorSlots(history)]).toEqual([
      ['AAPL', 1],
      ['KO', 2],
    ]);
  });
});

describe('the allocation', () => {
  const positionsOf = (count: number) =>
    Array.from({ length: count }, (_, i) =>
      toPosition(holding(`T${i}`, { remaining: 1, currentPrice: 100 + i, unrealizedGain: 0 })),
    );
  const slots = new Map(Array.from({ length: 9 }, (_, i) => [`T${i}`, i + 1]));

  it('gives cash and every stock its share of the whole', () => {
    const slices = allocation(positionsOf(1), 300, slots);
    expect(slices.map((s) => [s.name, s.share])).toEqual([
      ['T0', 0.25],
      ['Cash', 0.75],
    ]);
  });

  it('folds the smallest stocks into Other when there are too many, and still adds up to one', () => {
    const slices = allocation(positionsOf(9), 0, slots);
    expect(slices.map((s) => s.name)).toEqual(['T3', 'T4', 'T5', 'T6', 'T7', 'T8', 'Other']);
    expect(slices.reduce((total, s) => total + s.share, 0)).toBeCloseTo(1);
  });

  it('is empty for an empty portfolio', () => {
    expect(allocation([], 0, slots)).toEqual([]);
  });
});
