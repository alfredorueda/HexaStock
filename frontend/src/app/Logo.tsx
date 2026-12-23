import styles from './app.module.css';

export function Logo() {
  return (
    <span className={styles.logo}>
      <svg viewBox="0 0 32 32" width="28" height="28" fill="none" strokeWidth="5" strokeLinejoin="round" aria-hidden>
        <path d="M16 4.5 26 10.25v11.5" stroke="var(--brand-text)" />
        <path d="M23.4 23.3 16 27.5 6 21.75v-11.5L13.4 6" stroke="currentColor" />
      </svg>
      HexaStock
    </span>
  );
}
