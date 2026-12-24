import { useId } from 'react';
import styles from './ui.module.css';

type Props<T extends string> = {
  label: string;
  value: T;
  options: { value: T; label: string }[];
  onChange: (value: T) => void;
  stretch?: boolean;
};

/** One choice among a few. Real radio buttons underneath, so arrow keys work. */
export function Segmented<T extends string>({ label, value, options, onChange, stretch }: Props<T>) {
  const name = useId();
  return (
    <div
      role="radiogroup"
      aria-label={label}
      className={[styles.segmented, stretch && styles.stretch].filter(Boolean).join(' ')}
    >
      {options.map((option) => (
        <label key={option.value}>
          <input
            type="radio"
            name={name}
            value={option.value}
            checked={option.value === value}
            onChange={() => onChange(option.value)}
          />
          {option.label}
        </label>
      ))}
    </div>
  );
}
