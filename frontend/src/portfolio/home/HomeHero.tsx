import { type PointerEvent, useState } from 'react';
import { useUser } from '@/auth/session';
import { height, line } from '@/portfolio/charts/geometry';
import { periodStart } from '@/portfolio/model/statistics';
import type { Valuation } from '@/portfolio/model/valuation';
import { type ValuePoint, gainOf, inPeriod } from '@/portfolio/model/valueHistory';
import { axisMonth, clock, date, greeting, money } from '@/shared/format/format';
import { Delta } from '@/shared/ui/Delta';
import { Amount } from './Amount';
import styles from './home.module.css';

type Props = {
  all: Pick<Valuation, 'total' | 'netDeposits'>;
  /** Undefined while it is on its way, and empty when the past is not known. */
  points: ValuePoint[] | undefined;
  now: Date;
  /** When these prices came, if there are no newer ones because the last try has failed. */
  pricesOf: number | undefined;
};

/** Everything the person owns: one figure and the way it came. Pointing at a day tells that day. */
export function HomeHero({ all, points, now, pricesOf }: Props) {
  const user = useUser();
  const [pointed, setPointed] = useState<number | null>(null);
  const year = points ? inPeriod(points, periodStart('12m', now)).shown : [];
  const day = pointed === null ? undefined : year[pointed];
  const gain = gainOf(day ?? { at: 0, value: all.total, netDeposits: all.netDeposits });
  return (
    <section className={`${styles.hero} on-ink`} aria-label="Everything together">
      <div className={styles.heroText}>
        <p className={styles.greeting}>
          {greeting(now)}
          {user && `, ${user.displayName.split(' ')[0]}`}
        </p>
        <p className={styles.heroLabel}>{day ? date(day.at) : 'All your portfolios'}</p>
        <p className={styles.heroNumber}>
          <Amount value={day?.value ?? all.total} />
        </p>
        <p className={styles.heroGain}>
          <Delta value={gain} pill />
          <span>{`${gain < 0 ? 'lost' : 'gained'} ${day ? 'by that day' : 'so far'}`}</span>
        </p>
        {pricesOf !== undefined && (
          <p className={styles.heroNote}>Prices could not be updated. Showing those of {clock(pricesOf)}</p>
        )}
      </div>
      {year.length > 1 && <Wave points={year} pointed={day && pointed} onPoint={setPointed} />}
    </section>
  );
}

type WaveProps = { points: ValuePoint[]; pointed: number | null | undefined; onPoint: (index: number | null) => void };

function Wave({ points, pointed, onPoint }: WaveProps) {
  const last = points.length - 1;
  const values = points.map((point) => point.value);
  // From zero, so that the height of the wave is the amount of money.
  const top = Math.max(...values) * 1.04;
  const path = line(values, 0, top);
  const index = pointed ?? last;
  const shown = points[index];
  if (!shown) return null;

  const point = (event: PointerEvent<HTMLInputElement>) => {
    const box = event.currentTarget.getBoundingClientRect();
    const fraction = (event.clientX - box.left) / (box.width || 1);
    onPoint(Math.round(Math.min(Math.max(fraction, 0), 1) * last));
  };
  return (
    <div className={styles.wave}>
      <div className={styles.plot}>
        <svg viewBox="0 0 100 100" preserveAspectRatio="none" aria-hidden>
          <defs>
            <linearGradient id="wave" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0" stopColor="var(--series-1)" stopOpacity="0.6" />
              <stop offset="1" stopColor="var(--series-1)" stopOpacity="0.04" />
            </linearGradient>
          </defs>
          <path d={`${path}L100 100L0 100Z`} fill="url(#wave)" />
          <path d={path} className={styles.waveLine} />
        </svg>
        <span
          className={styles.dot}
          data-today={pointed === null || pointed === undefined ? '' : undefined}
          style={{ left: `${(100 * index) / last}%`, top: `${height(shown.value, 0, top)}%` }}
        />
        {/* A slider gives the keyboard and the screen reader the same as the pointer. */}
        <input
          type="range"
          min={0}
          max={last}
          value={index}
          aria-label="Value on a day of the last twelve months"
          aria-valuetext={`${date(shown.at)}: ${money(shown.value)}`}
          onChange={(event) => onPoint(event.target.valueAsNumber)}
          onPointerMove={point}
          onPointerLeave={() => onPoint(null)}
          onBlur={() => onPoint(null)}
        />
      </div>
      <p className={styles.waveEnds} aria-hidden>
        <span>{axisMonth(points[0]?.at ?? 0)}</span>
        <span>Today</span>
      </p>
    </div>
  );
}
