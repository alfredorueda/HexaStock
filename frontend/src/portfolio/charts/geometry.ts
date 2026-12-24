/** One piece of a ring between two fractions (0 to 1) of the turn, clockwise from the top. */
export function ringPiece(from: number, to: number, center: number, outer: number, inner: number): string {
  // An arc cannot start and end at the same point, so a full ring stops just before it.
  const end = Math.min(to, from + 0.9999);
  const at = (fraction: number, radius: number) => {
    const angle = 2 * Math.PI * fraction - Math.PI / 2;
    return `${(center + radius * Math.cos(angle)).toFixed(2)} ${(center + radius * Math.sin(angle)).toFixed(2)}`;
  };
  const large = end - from > 0.5 ? 1 : 0;
  return (
    `M${at(from, outer)}A${outer} ${outer} 0 ${large} 1 ${at(end, outer)}` +
    `L${at(end, inner)}A${inner} ${inner} 0 ${large} 0 ${at(from, inner)}Z`
  );
}

export type Span = { from: number; to: number };

/**
 * Places the shares one after another around the ring, with a small gap between them. A share
 * smaller than the gap keeps a sliver, so nothing that exists disappears from the ring.
 */
export function spans(shares: number[], gap: number): Span[] {
  let start = 0;
  return shares.map((share) => {
    const from = start;
    start += share;
    return { from, to: shares.length === 1 ? 1 : from + Math.max(share - gap, 0.004) };
  });
}

/** A line through values at equal steps, in a square of 100 × 100. The highest limit is at the top. */
export function line(values: number[], low: number, high: number): string {
  const steps = Math.max(values.length - 1, 1);
  return values
    .map((value, i) => `${i ? 'L' : 'M'}${((100 * i) / steps).toFixed(2)} ${height(value, low, high).toFixed(2)}`)
    .join('');
}

/** How far down a value is in that square. */
export const height = (value: number, low: number, high: number) => 100 * (1 - (value - low) / (high - low || 1));

export type Tile = { x: number; y: number; width: number; height: number };

/**
 * A tree map: tiles whose areas are in proportion to the values, as close to squares as they can be
 * ("squarified"). Values go from largest to smallest; the answer is in percentages of a box that is
 * `aspect` times wider than high.
 */
export function tiles(values: number[], aspect: number): Tile[] {
  const total = values.reduce((sum, value) => sum + value, 0);
  const box = { x: 0, y: 0, width: aspect, height: 1 };
  let rest = values.map((value) => (value / total) * aspect);
  const placed: Tile[] = [];
  while (rest.length > 0) {
    const side = Math.min(box.width, box.height);
    let count = 1;
    while (count < rest.length && longest(rest.slice(0, count + 1), side) <= longest(rest.slice(0, count), side))
      count++;
    const row = rest.slice(0, count);
    const depth = row.reduce((sum, area) => sum + area, 0) / side;
    const across = box.width >= box.height;
    let along = 0;
    for (const area of row) {
      const length = area / depth;
      placed.push(
        across
          ? { x: box.x, y: box.y + along, width: depth, height: length }
          : { x: box.x + along, y: box.y, width: length, height: depth },
      );
      along += length;
    }
    if (across) {
      box.x += depth;
      box.width -= depth;
    } else {
      box.y += depth;
      box.height -= depth;
    }
    rest = rest.slice(count);
  }
  return placed.map((tile) => ({
    x: (100 * tile.x) / aspect,
    y: 100 * tile.y,
    width: (100 * tile.width) / aspect,
    height: 100 * tile.height,
  }));
}

/** The proportions of the least square tile when these areas share one side of the box. */
function longest(areas: number[], side: number) {
  const depth = areas.reduce((sum, area) => sum + area, 0) / side;
  return Math.max(...areas.map((area) => Math.max(depth ** 2 / area, area / depth ** 2)));
}
