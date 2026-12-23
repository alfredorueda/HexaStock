// A field of hexagons, drawn once. Rows alternate by half a cell, as in a real comb.
const R = 46;
const W = Math.sqrt(3) * R;
const ROWS = 9;
const COLUMNS = 8;
/** The cells that are filled, by row and column: a small swarm, not a pattern. */
const FILLED: Record<string, string> = {
  '2-4': 'var(--honey)',
  '3-4': 'color-mix(in srgb, var(--honey) 38%, transparent)',
  '3-5': 'color-mix(in srgb, var(--honey) 62%, transparent)',
  '4-5': 'color-mix(in srgb, var(--honey) 16%, transparent)',
  '5-3': 'color-mix(in srgb, var(--honey) 10%, transparent)',
  '1-6': 'color-mix(in srgb, var(--honey) 22%, transparent)',
  '6-5': 'color-mix(in srgb, var(--honey) 8%, transparent)',
};

const corner = (cx: number, cy: number, r: number, i: number) => {
  const angle = (Math.PI / 3) * i - Math.PI / 2;
  return `${(cx + r * Math.cos(angle)).toFixed(1)},${(cy + r * Math.sin(angle)).toFixed(1)}`;
};
const hexagon = (cx: number, cy: number) => [0, 1, 2, 3, 4, 5].map((i) => corner(cx, cy, R - 4, i)).join(' ');

const CELLS = Array.from({ length: ROWS * COLUMNS }, (_, n) => {
  const row = Math.floor(n / COLUMNS);
  const column = n % COLUMNS;
  return { key: `${row}-${column}`, points: hexagon(W * (column + (row % 2) / 2), R * 1.5 * row) };
});

export function Honeycomb({ className }: { className?: string }) {
  return (
    <svg
      className={className}
      viewBox={`0 0 ${(W * (COLUMNS - 1)).toFixed(0)} ${R * 1.5 * (ROWS - 1)}`}
      preserveAspectRatio="xMaxYMid slice"
      strokeLinejoin="round"
      aria-hidden
    >
      {CELLS.map(({ key, points }) => (
        <polygon key={key} points={points} fill={FILLED[key] ?? 'none'} stroke="var(--line)" strokeWidth="1.5" />
      ))}
    </svg>
  );
}
