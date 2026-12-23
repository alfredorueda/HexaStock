import { useId } from 'react';
import { height, line } from '@/portfolio/charts/geometry';
import { type ValuePoint, gainOf } from '@/portfolio/model/valueHistory';
import styles from './home.module.css';

/** How the gain went up and down: green above zero, red below. The figure beside it says the same in words. */
export function GainLine({ points }: { points: ValuePoint[] }) {
  const id = useId();
  const gains = points.map(gainOf);
  const high = Math.max(0, ...gains);
  const low = Math.min(0, ...gains);
  if (high === low) return null;

  const zero = height(0, low, high);
  // The line has a thickness: a little below zero, so that a gain of nothing is not half red.
  const change = Math.min(zero + 2, 100);
  const path = line(gains, low, high);
  const colours = [
    { offset: 0, colour: 'var(--gain-fill)' },
    { offset: change, colour: 'var(--gain-fill)' },
    { offset: change, colour: 'var(--loss-fill)' },
    { offset: 100, colour: 'var(--loss-fill)' },
  ];
  return (
    <svg className={styles.gainLine} viewBox="0 0 100 100" preserveAspectRatio="none" aria-hidden>
      <linearGradient id={id} gradientUnits="userSpaceOnUse" x1="0" y1="0" x2="0" y2="100">
        {colours.map(({ offset, colour }, i) => (
          <stop key={i} offset={`${offset}%`} stopColor={colour} />
        ))}
      </linearGradient>
      <path d={`${path}L100 ${zero}L0 ${zero}Z`} fill={`url(#${id})`} fillOpacity={0.16} />
      <line x1="0" x2="100" y1={zero} y2={zero} className={styles.zero} />
      <path d={path} className={styles.line} stroke={`url(#${id})`} />
    </svg>
  );
}
