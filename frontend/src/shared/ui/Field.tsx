import { type InputHTMLAttributes, type ReactNode, useId } from 'react';
import styles from './ui.module.css';

type Props = Omit<InputHTMLAttributes<HTMLInputElement>, 'prefix'> & {
  /** Marks the field where a sheet puts the focus when it opens. */
  'data-start'?: string | boolean;
  label: string;
  hint?: ReactNode;
  error?: string;
  prefix?: ReactNode;
  suffix?: ReactNode;
};

export function Field({ label, hint, error, prefix, suffix, id, ...input }: Props) {
  const generated = useId();
  const inputId = id ?? generated;
  const noteId = `${inputId}-note`;
  return (
    <div className={styles.field}>
      <label className={styles.label} htmlFor={inputId}>
        {label}
      </label>
      <div className={styles.control} data-invalid={error ? '' : undefined}>
        {prefix && <span className={styles.affix}>{prefix}</span>}
        <input
          id={inputId}
          aria-invalid={error ? true : undefined}
          aria-describedby={error || hint ? noteId : undefined}
          {...input}
        />
        {suffix}
      </div>
      {(error || hint) && (
        <div id={noteId} className={error ? styles.fieldError : styles.hint}>
          {error ?? hint}
        </div>
      )}
    </div>
  );
}
