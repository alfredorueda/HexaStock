import type { ReactNode } from 'react';
import { Logo } from '@/app/Logo';
import { ThemeButton } from '@/app/ThemeButton';
import { Honeycomb } from './Honeycomb';
import styles from './auth.module.css';

type Props = { title: string; intro?: ReactNode; children: ReactNode; footer?: ReactNode };

/** The page around signing in and registering. On wide screens a dark panel says what HexaStock is for. */
export function AuthScreen({ title, intro, children, footer }: Props) {
  return (
    <div className={styles.screen}>
      <div className={`${styles.side} on-ink`}>
        <Honeycomb className={styles.comb} />
        <Logo />
        <p className={styles.promise}>
          Your shares, your cash, and what each sale <em>really earned</em>.
        </p>
      </div>
      <main className={styles.panel}>
        <div className={styles.theme}>
          <ThemeButton />
        </div>
        <div className={styles.content}>
          <h1>{title}</h1>
          {intro && <p className={styles.intro}>{intro}</p>}
          {children}
          {footer && <p className={styles.footer}>{footer}</p>}
        </div>
      </main>
    </div>
  );
}
