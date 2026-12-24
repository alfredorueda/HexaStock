import type { ReactNode } from 'react';
import styles from './ui.module.css';

type Props = {
  title?: string;
  note?: ReactNode;
  action?: ReactNode;
  className?: string;
  children: ReactNode;
};

export function Card({ title, note, action, className, children }: Props) {
  return (
    <section className={[styles.card, className].filter(Boolean).join(' ')} aria-label={title}>
      {title && (
        <header className={styles.cardHead}>
          <div>
            <h2>{title}</h2>
            {note && <p>{note}</p>}
          </div>
          {action}
        </header>
      )}
      {children}
    </section>
  );
}
