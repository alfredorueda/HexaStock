import { signedMoney, signedPercent } from '@/shared/format/format';
import { type Slot, StockMark } from '@/shared/ui/StockMark';
import styles from './charts.module.css';

export type GainRow = { name: string; value: number; ratio?: number; slot: Slot | undefined };

/** One bar per stock from a shared zero line: gains to the right, losses to the left. */
export function GainBars({ rows }: { rows: GainRow[] }) {
  const gains = Math.max(0, ...rows.map((row) => row.value));
  const losses = Math.max(0, ...rows.map((row) => -row.value));
  const range = gains + losses || 1;
  const zero = (losses / range) * 100;
  return (
    <ul className={styles.gainBars}>
      {rows.map((row) => {
        const width = (Math.abs(row.value) / range) * 100;
        return (
          <li key={row.name}>
            <span className={styles.gainName}>
              <StockMark slot={row.slot} />
              {row.name}
            </span>
            <span className={styles.gainTrack} aria-hidden>
              <span className={styles.gainZero} style={{ left: `${zero}%` }} />
              <span
                className={styles.gainBar}
                data-loss={row.value < 0 ? '' : undefined}
                style={{ left: `${row.value < 0 ? zero - width : zero}%`, width: `${width}%` }}
              />
            </span>
            <span className={styles.gainValue}>
              {signedMoney(row.value)}
              {row.ratio !== undefined && <small>{signedPercent(row.ratio)}</small>}
            </span>
          </li>
        );
      })}
    </ul>
  );
}
