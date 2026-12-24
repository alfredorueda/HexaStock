import { dateAxis, momentFormat, niceAxis } from './axis';
import { height, line, ringPiece, spans, tiles } from './geometry';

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

  it.each([
    [[0.01], true, ['$0.00', '$0.01']],
    [[0.09], true, ['$0.00', '$0.05', '$0.10']],
    [[9], true, ['$0.00', '$2.50', '$5.00', '$7.50', '$10.00']],
    [[300, 309], false, ['$300.00', '$302.50', '$305.00', '$307.50', '$310.00']],
    [[95, 97], false, ['$95.00', '$95.50', '$96.00', '$96.50', '$97.00']],
    [[1_000_000, 1_050_000], false, ['$1M', '$1.02M', '$1.04M', '$1.06M']],
    [[7], true, ['$0', '$2', '$4', '$6', '$8']],
    [[-900_000, 1_200_000], true, ['\u2212$1M', '$0', '$1M', '$2M']],
  ])('writes the exact amount of every mark for %j', (values, zero, marks) => {
    const { ticks, format } = niceAxis(values, { zero });
    expect(ticks.map(format)).toEqual(marks);
  });

  it('marks months in a long period, Mondays in some weeks and days in a few', () => {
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
    const days = dateAxis(day(2, 3), day(2, 5));
    expect(days.ticks.map(days.format)).toEqual(['Mar 3', 'Mar 4', 'Mar 5']);
    const twoWeeks = dateAxis(day(2, 3), day(2, 17));
    expect(twoWeeks.ticks.map(twoWeeks.format)).toEqual(['Mar 3', 'Mar 6', 'Mar 9', 'Mar 12', 'Mar 15']);
  });

  it.each([
    [48, 'seconds', ['10:00:00', '10:00:04']],
    [15 * 60, 'minutes', ['10:00', '10:01']],
    [2 * 86_400, 'hours of two days', ['Mar 3, 10:00', 'Mar 3, 14:00']],
    [5 * 86_400, 'hours of some days', ['Mar 3, 10:00', 'Mar 3, 20:00']],
    [30 * 86_400, 'days', ['Mar 3', 'Mar 5']],
  ])('marks %i seconds with %s', (seconds, _what, marks) => {
    const from = new Date(2026, 2, 3, 10).getTime();
    const format = momentFormat(from, from + seconds * 1000);
    expect([from, from + (seconds * 1000) / 12].map(format)).toEqual(marks);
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

describe('the tree map', () => {
  it.each([4, 0.8])('fills a box of proportion %s with areas like the values', (aspect) => {
    const values = [50, 20, 15, 10, 4, 1];
    const placed = tiles(values, aspect);
    placed.forEach((tile, i) => {
      expect((tile.width * tile.height) / 100).toBeCloseTo(values[i] ?? 0);
      expect(tile.x + tile.width).toBeLessThan(100.001);
      expect(tile.y + tile.height).toBeLessThan(100.001);
    });
    const apart = placed.every((a, i) =>
      placed.slice(i + 1).every((b) => {
        const wide = Math.min(a.x + a.width, b.x + b.width) - Math.max(a.x, b.x);
        const high = Math.min(a.y + a.height, b.y + b.height) - Math.max(a.y, b.y);
        return wide < 0.001 || high < 0.001;
      }),
    );
    expect(apart).toBe(true);
  });

  it('has one tile for one stock, and none for none', () => {
    expect(tiles([7], 4)).toEqual([{ x: 0, y: 0, width: 100, height: 100 }]);
    expect(tiles([], 4)).toEqual([]);
  });
});

it('draws a line from the left to the right, with the highest value at the top', () => {
  expect(line([0, 10, 5], 0, 10)).toBe('M0.00 100.00L50.00 0.00L100.00 50.00');
  expect(height(3, 3, 3)).toBe(100);
});
