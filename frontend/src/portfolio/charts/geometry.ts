/** One piece of a ring between two fractions (0 to 1) of the turn, clockwise from the top. */
export function ringPiece(from: number, to: number, centre: number, outer: number, inner: number): string {
  // An arc cannot start and end at the same point, so a full ring stops just before it.
  const end = Math.min(to, from + 0.9999);
  const at = (fraction: number, radius: number) => {
    const angle = 2 * Math.PI * fraction - Math.PI / 2;
    return `${(centre + radius * Math.cos(angle)).toFixed(2)} ${(centre + radius * Math.sin(angle)).toFixed(2)}`;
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
