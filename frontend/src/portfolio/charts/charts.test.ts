import { dateAxis, niceAxis } from './axis';
import { ringPiece, spans } from './geometry';

describe('the axis', () => {
  it('uses round marks that cover the values and include zero', () => {
    expect(niceAxis([20_000, -2_000]).ticks).toEqual([-10_000, 0, 10_000, 20_000]);
    expect(niceAxis([3.2, 7.1]).ticks).toEqual([0, 2, 4, 6, 8]);
    expect(niceAxis([-40, -5]).ticks).toEqual([-40, -30, -20, -10, 0]);
  });

  it('writes every mark in one style', () => {
    const { ticks, format } = niceAxis([26_000]);
    expect(ticks.map(format)).toEqual(['$0', '$10K', '$20K', '$30K']);
  });

  it('fits a line without zero, and does not turn a small change into a cliff', () => {
    expect(niceAxis([31_000, 38_500], { zero: false }).ticks).toEqual([30_000, 32_000, 34_000, 36_000, 38_000, 40_000]);
    expect(niceAxis([10_000, 10_004], { zero: false }).ticks).toEqual([9_900, 10_000, 10_100, 10_200]);
    const { ticks, format } = niceAxis([20_000, 21_000], { zero: false });
    expect(ticks.map(format)).toEqual(['$20,000', '$20,250', '$20,500', '$20,750', '$21,000']);
  });

  it('marks months in a long period and Mondays in a short one', () => {
    const day = (month: number, date: number) => new Date(2026, month, date).getTime();
    const year = dateAxis(day(0, 5), day(11, 23));
    expect(year.ticks.map(year.format)).toEqual([
      'Feb 2026',
      'Apr 2026',
      'Jun 2026',
      'Aug 2026',
      'Oct 2026',
      'Dec 2026',
    ]);
    const month = dateAxis(day(2, 3), day(2, 31));
    expect(month.ticks.map(month.format)).toEqual(['Mar 9', 'Mar 16', 'Mar 23', 'Mar 30']);
  });

  it('survives having nothing to show', () => {
    expect(niceAxis([]).ticks.length).toBeGreaterThan(0);
    expect(niceAxis([0, 0]).ticks).toContain(0);
  });
});

describe('the ring', () => {
  it('places the shares one after another with a gap', () => {
    const [first, second] = spans([0.25, 0.75], 0.01);
    expect(first).toEqual({ from: 0, to: 0.24 });
    expect(second).toEqual({ from: 0.25, to: 0.99 });
  });

  it('keeps a tiny share visible, and closes the ring when there is only one', () => {
    const [tiny] = spans([0.001, 0.999], 0.01);
    expect(tiny && tiny.to - tiny.from).toBeCloseTo(0.004);
    expect(spans([1], 0.01)).toEqual([{ from: 0, to: 1 }]);
  });

  it('takes the long way round for more than half of the ring', () => {
    expect(ringPiece(0, 0.25, 100, 90, 70)).toBe(
      'M100.00 10.00A90 90 0 0 1 190.00 100.00L170.00 100.00A70 70 0 0 0 100.00 30.00Z',
    );
    expect(ringPiece(0, 0.75, 100, 90, 70)).toContain('A90 90 0 1 1 10.00 100.00');
  });
});
