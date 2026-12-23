import type { ReactNode } from 'react';
import type { Slice } from '@/portfolio/model/valuation';
import { slotColour } from '@/shared/ui/StockMark';
import styles from './charts.module.css';
import { ringPiece, spans } from './geometry';

const SIZE = 240;
const OUTER = 114;
const INNER = 88;

type Props = {
  slices: Slice[];
  active: string | null;
  onActivate: (name: string | null) => void;
  children: ReactNode;
};

/**
 * The allocation donut, as a hexagon: each part takes its share of the outline. The legend beside
 * it carries the same names and figures as text, so the drawing itself is hidden from screen readers.
 */
export function HexRing({ slices, active, onActivate, children }: Props) {
  const placed = spans(
    slices.map((slice) => slice.share),
    0.007,
  );
  return (
    <div className={styles.ring}>
      <svg viewBox={`0 0 ${SIZE} ${SIZE}`} aria-hidden>
        {slices.map((slice, i) => {
          const span = placed[i];
          return (
            span && (
              <path
                key={slice.name}
                d={ringPiece(span.from, span.to, SIZE / 2, OUTER, INNER)}
                fill={slotColour(slice.slot)}
                stroke={slotColour(slice.slot)}
                data-dimmed={active !== null && active !== slice.name ? '' : undefined}
                onPointerEnter={() => onActivate(slice.name)}
                onPointerLeave={() => onActivate(null)}
              />
            )
          );
        })}
      </svg>
      <div className={styles.ringCentre}>{children}</div>
    </div>
  );
}
