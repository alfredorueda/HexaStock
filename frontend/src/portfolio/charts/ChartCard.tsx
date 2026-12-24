import { type ReactNode, useState } from 'react';
import { Card } from '@/shared/ui/Card';
import ui from '@/shared/ui/ui.module.css';
import styles from './charts.module.css';

type Column = { label: string; numeric?: boolean };
type Props = {
  title: string;
  note: string;
  legend?: { label: string; color: string }[];
  /** Choices that change the figures, for the chart and the table alike. */
  controls?: ReactNode;
  columns: Column[];
  rows: ReactNode[][];
  children: ReactNode;
};

/** A chart and the same figures as a table: nothing can be read only by hovering. */
export function ChartCard({ title, note, legend, controls, columns, rows, children }: Props) {
  const [asTable, setAsTable] = useState(false);
  return (
    <Card
      title={title}
      note={note}
      action={
        <button type="button" className={ui.link} aria-pressed={asTable} onClick={() => setAsTable(!asTable)}>
          {asTable ? 'Show chart' : 'Show table'}
        </button>
      }
    >
      {controls}
      {asTable ? (
        // It scrolls, so the keyboard must be able to reach it.
        <div className={styles.tableScroll} role="group" aria-label={`Table: ${title}`} tabIndex={0}>
          <table className={styles.table}>
            <thead>
              <tr>
                {columns.map((column) => (
                  <th key={column.label} scope="col" data-numeric={column.numeric ? '' : undefined}>
                    {column.label}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {rows.map((row, i) => (
                <tr key={i}>
                  {row.map((cell, j) => (
                    <td key={j} data-numeric={columns[j]?.numeric ? '' : undefined}>
                      {cell}
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <>
          {legend && (
            <ul className={styles.legend}>
              {legend.map((item) => (
                <li key={item.label}>
                  <span style={{ background: item.color }} aria-hidden />
                  {item.label}
                </li>
              ))}
            </ul>
          )}
          <div className={styles.plot}>{children}</div>
        </>
      )}
    </Card>
  );
}
