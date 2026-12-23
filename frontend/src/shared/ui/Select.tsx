import { ChevronDown } from 'lucide-react';
import type { ReactNode } from 'react';
import styles from './ui.module.css';

type Props = { label: string; value: string; onChange: (value: string) => void; children: ReactNode };

export function Select({ label, value, onChange, children }: Props) {
  return (
    <div className={styles.select}>
      <select aria-label={label} value={value} onChange={(event) => onChange(event.target.value)}>
        {children}
      </select>
      <ChevronDown size={16} aria-hidden />
    </div>
  );
}
