import { money } from '@/shared/format/format';
import styles from './home.module.css';

/** A sum of money whose cents step back, so the eye takes the figure in at once. */
export function Amount({ value }: { value: number }) {
  const text = money(value);
  return (
    <>
      {text.slice(0, -3)}
      <span className={styles.cents}>{text.slice(-3)}</span>
    </>
  );
}
