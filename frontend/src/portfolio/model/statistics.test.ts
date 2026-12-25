import { deposit, purchase, sale, withdrawal } from '@/test/transactions';
import { bucketFor, flow, investedOverTime, periodStart, sales, summarize, within } from './statistics';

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

  it('are summarized', () => {
    const summary = summarize(sales(history));
    expect(summary).toMatchObject({ count: 2, realized: 100, winners: 1, winRate: 0.5, average: 50 });
    expect(summary.best?.ticker).toBe('AAPL');
    expect(summary.worst?.ticker).toBe('KO');
  });

  it('have an empty summary when nothing was sold', () => {
    expect(summarize([])).toMatchObject({ count: 0, realized: 0, winRate: 0, best: null, worst: null });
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

describe('the flow per hour', () => {
  const labels = (...days: string[]) =>
    flow(
      days.map((day) => deposit(day, 1)),
      'hour',
    ).map((point) => point.label);

  it('is told by the hour alone within one day', () => {
    expect(labels('2026-01-02T10:05:00', '2026-01-02T12:30:00')).toEqual(['10:00', '11:00', '12:00']);
  });

  it('is told with the day when there are several, so that no two labels are the same', () => {
    const twoDays = labels('2026-01-01T10:05:00', '2026-01-02T10:05:00');
    expect([twoDays[0], twoDays.at(-1)]).toEqual(['Jan 1, 10:00', 'Jan 2, 10:00']);
    expect(new Set(twoDays).size).toBe(twoDays.length);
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

  it('never goes back in time, even if the clock of the server is ahead', () => {
    const early = new Date('2026-03-20T11:00:00');
    const times = investedOverTime(history, null, early).map((p) => p.at);
    expect(times).toEqual([...times].sort((a, b) => a - b));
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

describe('where summer time starts at midnight', () => {
  beforeEach(() => vi.stubEnv('TZ', 'America/Santiago'));
  afterEach(() => vi.unstubAllEnvs());
  it.each(['day', 'month'] as const)('no movement is left out of the flow per %s', (bucket) => {
    // On September 6, 2026, the clocks of Chile go from 23:59 to 01:00.
    const points = flow(
      [deposit('2026-09-06T10:00:00', 100), withdrawal('2026-09-20T10:00:00', 30), deposit('2026-10-03T10:00:00', 7)],
      bucket,
    );
    expect(points.reduce((total, point) => total + point.net, 0)).toBe(77);
  });
});
