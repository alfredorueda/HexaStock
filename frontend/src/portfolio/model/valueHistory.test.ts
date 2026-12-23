import { inPeriod, valueOverTime } from './valueHistory';

const NOW = new Date(2026, 2, 10, 17, 30);
const history = [
  { date: '2026-03-07', value: 1000, netDeposits: 1000 },
  { date: '2026-03-08', value: 1040, netDeposits: 1000 },
  { date: '2026-03-09', value: 1530.5, netDeposits: 1500 },
];
const current = { total: 1560.1, netDeposits: 1500 };

describe('the value over time', () => {
  it('ends today with the total of the page', () => {
    const points = valueOverTime(history, NOW, current);
    expect(points).toHaveLength(4);
    expect(points.at(-1)).toEqual({ at: new Date(2026, 2, 10).getTime(), value: 1560.1, netDeposits: 1500 });
  });

  it('puts every value on its own day, whatever the time zone', () => {
    expect(valueOverTime(history, NOW, current).map((point) => new Date(point.at).getDate())).toEqual([7, 8, 9, 10]);
  });

  it('prefers the present if the server already closed the day', () => {
    const late = [...history, { date: '2026-03-10', value: 1, netDeposits: 1 }];
    expect(valueOverTime(late, NOW, current)).toEqual(valueOverTime(history, NOW, current));
  });
});

describe('a period', () => {
  const points = valueOverTime(history, NOW, current);

  it('counts the gain since the last close before it, and leaves deposits out', () => {
    const { shown, gain } = inPeriod(points, new Date(2026, 2, 9));
    expect(shown).toHaveLength(2);
    expect(gain).toBe(20.1);
  });

  it('counts everything when it covers the whole history', () => {
    const { shown, gain } = inPeriod(points, null);
    expect(shown).toHaveLength(4);
    expect(gain).toBe(60.1);
    expect(inPeriod(points, new Date(2020, 0, 1)).gain).toBe(gain);
  });
});
