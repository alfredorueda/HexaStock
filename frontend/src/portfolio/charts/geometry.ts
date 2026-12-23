type Point = readonly [x: number, y: number];

/** The point at a fraction (0 to 1) of a hexagon's outline, clockwise from its top corner. */
function onHexagon(fraction: number, centre: number, radius: number): Point {
  const position = fraction * 6;
  const side = Math.min(Math.floor(position), 5);
  const [x1, y1] = corner(side, centre, radius);
  const [x2, y2] = corner(side + 1, centre, radius);
  const along = position - side;
  return [x1 + (x2 - x1) * along, y1 + (y2 - y1) * along];
}

function corner(index: number, centre: number, radius: number): Point {
  const angle = (Math.PI / 3) * index - Math.PI / 2;
  return [centre + radius * Math.cos(angle), centre + radius * Math.sin(angle)];
}

/**
 * One piece of a hexagonal ring between two fractions of its outline. Both ends are cut along a
 * line towards the centre, so a piece that ends near a corner still has a clean edge.
 */
export function ringPiece(from: number, to: number, centre: number, outer: number, inner: number): string {
  const stops = [from];
  for (let i = Math.floor(from * 6) + 1; i < to * 6; i++) stops.push(i / 6);
  stops.push(to);
  const points = [
    ...stops.map((stop) => onHexagon(stop, centre, outer)),
    ...stops.reverse().map((stop) => onHexagon(stop, centre, inner)),
  ];
  return `M${points.map(([x, y]) => `${x.toFixed(2)} ${y.toFixed(2)}`).join('L')}Z`;
}

export type Span = { from: number; to: number };

/**
 * Places the shares one after another along the outline, with a small gap between them. A share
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
