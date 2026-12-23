import { CircleAlert, Hexagon } from 'lucide-react';
import type { CSSProperties, ReactNode } from 'react';
import { problemOf } from '@/api/problem';
import { Button } from './Button';
import styles from './ui.module.css';

export function Skeleton({ width, height }: { width?: CSSProperties['width']; height: number }) {
  return <span className={styles.skeleton} style={{ width: width ?? '100%', height }} />;
}

export function Loading({ children }: { children: ReactNode }) {
  return (
    <div aria-busy="true">
      <span className="sr-only" role="status">
        Loading
      </span>
      {children}
    </div>
  );
}

type EmptyProps = { title: string; children?: ReactNode; action?: ReactNode };

export function Empty({ title, children, action }: EmptyProps) {
  return (
    <div className={styles.empty}>
      <Hexagon size={40} strokeWidth={1.5} aria-hidden />
      <h2>{title}</h2>
      {children && <p>{children}</p>}
      {action && <div className={styles.emptyActions}>{action}</div>}
    </div>
  );
}

/** What the server said went wrong, in its own words (Problem Details: title and detail). */
export function ProblemBanner({ error }: { error: unknown }) {
  const problem = problemOf(error);
  return (
    <div className={styles.problem} role="alert">
      <CircleAlert size={18} aria-hidden />
      <strong>{problem.title}</strong>
      {problem.detail && <p>{problem.detail}</p>}
    </div>
  );
}

export function Failure({ error, onRetry }: { error: unknown; onRetry?: () => void }) {
  const problem = problemOf(error);
  return (
    <div role="alert">
      <Empty
        title={problem.title}
        action={
          onRetry && (
            <Button look="quiet" onClick={onRetry}>
              Try again
            </Button>
          )
        }
      >
        {problem.detail}
      </Empty>
    </div>
  );
}
