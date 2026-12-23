import { deposit, purchase, sale, withdrawal } from '@/test/transactions';
import { bucketFor, flow, investedOverTime, periodStart, sales, summarise, within } from './statistics';

const history = [
  // Out of order on purpose: the API does not promise one.
  sale('2026-03-15T12:00:00', 'AAPL', 5, 130, 150),
  deposit('2026-01-05T09:00:00', 5000),
  purchase('2026-01-10T10:00:00', 'AAPL', 10, 100),
  sale('2026-03-20T12:00:00', 'KO', 10, 45, -50),
  purchase('2026-02-10T10:00:00', 'KO', 10, 50),
  withdrawal('2026-05-02T10:00:00', 700),
  deposit('2026-05-20T10:00:00', 200),
];

describe('sales', () => {
  it('come in the order they happened, with the cost of the shares sold', () => {
    expect(sales(history).map(({ ticker, proceeds, cost, profit }) => ({ ticker, proceeds, cost, profit }))).toEqual([
      { ticker: 'AAPL', proceeds: 650, cost: 500, profit: 150 },
      { ticker: 'KO', proceeds: 450, cost: 500, profit: -50 },
    ]);
  });

  it('are summarised', () => {
    const summary = summarise(sales(history));
    expect(summary).toMatchObject({ count: 2, realised: 100, winners: 1, winRate: 0.5, average: 50 });
    expect(summary.best?.ticker).toBe('AAPL');
    expect(summary.worst?.ticker).toBe('KO');
  });

  it('have an empty summary when nothing was sold', () => {
    expect(summarise([])).toMatchObject({ count: 0, realised: 0, winRate: 0, best: null, worst: null });
  });
});

describe('the flow per month', () => {
  const months = flow(history, 'month');

  it('keeps the months without movements', () => {
    expect(months.map((m) => m.label)).toEqual(['Jan 26', 'Feb 26', 'Mar 26', 'Apr 26', 'May 26']);
  });

  it('adds the profit of the sales of a month, and counts them', () => {
    expect(months[2]).toMatchObject({ profit: 100, sales: 2 });
    expect(months[3]).toMatchObject({ profit: 0, sales: 0 });
  });

  it('counts deposits up, withdrawals down, and leaves purchases and sales out', () => {
    expect(months[4]).toMatchObject({ deposits: 200, withdrawals: -700, net: -500 });
    expect(months[1]).toMatchObject({ deposits: 0, withdrawals: 0, net: 0 });
  });
});

describe('the size of the buckets', () => {
  it('follows the length of the history', () => {
    const on = (...days: string[]) => days.map((day) => deposit(day, 1));
    expect(bucketFor(on('2026-01-01T10:00:00', '2026-01-01T18:00:00'))).toBe('hour');
    expect(bucketFor(on('2026-01-01T10:00:00', '2026-01-20T10:00:00'))).toBe('day');
    expect(bucketFor(on('2026-01-01T10:00:00', '2026-06-01T10:00:00'))).toBe('month');
    expect(bucketFor([])).toBe('month');
  });
});

describe('invested capital', () => {
  const now = new Date('2026-06-01T00:00:00');

  it('goes up by what is paid and down by the cost of what is sold', () => {
    expect(investedOverTime(history, null, now).map((p) => p.invested)).toEqual([1000, 1500, 1000, 500, 500]);
  });

  it('starts a shorter period with what was already invested', () => {
    const points = investedOverTime(history, new Date('2026-03-01T00:00:00'), now);
    expect(points.map((p) => p.invested)).toEqual([1500, 1000, 500, 500]);
    expect(points[0]?.at).toBe(new Date('2026-03-01T00:00:00').getTime());
  });

  it('has nothing to draw without purchases', () => {
    expect(investedOverTime([deposit('2026-01-01T10:00:00', 5)], null, now)).toEqual([]);
  });
});

describe('periods', () => {
  it('keep only what happened inside them', () => {
    const now = new Date('2026-06-01T00:00:00');
    expect(within(history, periodStart('30d', now))).toHaveLength(2);
    expect(within(history, periodStart('90d', now))).toHaveLength(4);
    expect(within(history, periodStart('all', now))).toHaveLength(7);
  });
});
