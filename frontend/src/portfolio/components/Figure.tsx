import type { ReactNode } from 'react';

/** One figure of a strip: what it is, how much, and what it means. Goes inside a <dl>. */
export function Figure({ label, value, note }: { label: string; value: ReactNode; note: string }) {
  return (
    <div>
      <dt>{label}</dt>
      <dd>
        <strong>{value}</strong>
        <span>{note}</span>
      </dd>
    </div>
  );
}
