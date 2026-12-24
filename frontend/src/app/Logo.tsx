import styles from './app.module.css';

/** The name, and a label that says what the figures are: nobody should take them for real money. */
export function Logo() {
  return (
    <span className={styles.logo}>
      <svg viewBox="0 0 32 32" width="28" height="28" fill="none" strokeWidth="5" strokeLinejoin="round" aria-hidden>
        <path d="M16 4.5 26 10.25v11.5" stroke="var(--brand-2)" />
        <path d="M23.4 23.3 16 27.5 6 21.75v-11.5L13.4 6" stroke="currentColor" />
      </svg>
      <span className={styles.name}>
        HexaStock
        <small>Demo · simulated data</small>
      </span>
    </span>
  );
}
