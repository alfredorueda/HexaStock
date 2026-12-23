import styles from './ui.module.css';

export type Slot = number | 'cash' | 'other';

export function slotColour(slot: Slot | undefined) {
  if (slot === 'cash') return 'var(--series-cash)';
  if (typeof slot === 'number' && slot <= 8) return `var(--series-${slot})`;
  return 'var(--series-other)';
}

export function StockMark({ slot }: { slot: Slot | undefined }) {
  return <span className={styles.mark} style={{ background: slotColour(slot) }} aria-hidden />;
}
