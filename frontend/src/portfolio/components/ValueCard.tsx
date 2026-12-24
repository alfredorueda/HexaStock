import { type ReactNode, Suspense, lazy, useState } from 'react';
import { problemOf } from '@/api/problem';
import { useValueHistory } from '@/api/queries';
import { ChartCard } from '@/portfolio/charts/ChartCard';
import { PERIODS, type Period, periodStart } from '@/portfolio/model/statistics';
import { gainOf, inPeriod, valueOverTime } from '@/portfolio/model/valueHistory';
import type { Valuation } from '@/portfolio/model/valuation';
import { date, money, signedMoney } from '@/shared/format/format';
import { Card } from '@/shared/ui/Card';
import { Delta } from '@/shared/ui/Delta';
import { Segmented } from '@/shared/ui/Segmented';
import { Empty, Failure, Loading, Skeleton } from '@/shared/ui/States';
import styles from './components.module.css';

const TITLE = 'Value over time';
const HEIGHT = 260;

// The chart library is large, so the page does not wait for it.
const ValueChart = lazy(() => import('@/portfolio/charts/ValueChart'));

/** How the total got to where it is, and which part of it is gain. */
export function ValueCard({ portfolioId, valuation }: { portfolioId: string; valuation: Valuation }) {
  const history = useValueHistory(portfolioId);
  const [period, setPeriod] = useState<Period>('all');
  const now = new Date();

  // Not every provider of prices knows the past. Without it there is nothing to draw or to repair.
  if (history.error && problemOf(history.error).status === 501) return null;
  if (history.error && !history.data)
    return plain(<Failure error={history.error} onRetry={() => void history.refetch()} />);
  if (!history.data)
    return plain(
      <Loading>
        <Skeleton height={HEIGHT} />
      </Loading>,
    );

  const points = valueOverTime(history.data, now, valuation);
  if (points.length < 2)
    return plain(
      <Empty title="No line yet">
        It joins the value at the end of each day, and needs a price provider that knows past prices.
      </Empty>,
    );

  const { shown, gain } = inPeriod(points, periodStart(period, now));
  return (
    <ChartCard
      title={TITLE}
      note="Cash plus shares at the closing price of each day. The shaded part is what you have gained or lost."
      controls={
        <div className={styles.valueControls}>
          <Segmented label="Period of the chart" value={period} options={PERIODS} onChange={setPeriod} />
          <p>
            <Delta value={gain} /> in this period
          </p>
        </div>
      }
      columns={[
        { label: 'Day' },
        { label: 'Value', numeric: true },
        { label: 'Money put in', numeric: true },
        { label: 'Gain', numeric: true },
      ]}
      rows={[...shown]
        .reverse()
        .map((point) => [date(point.at), money(point.value), money(point.netDeposits), signedMoney(gainOf(point))])}
    >
      <Suspense fallback={<Skeleton height={HEIGHT} />}>
        <ValueChart points={shown} height={HEIGHT} />
      </Suspense>
    </ChartCard>
  );
}

const plain = (content: ReactNode) => <Card title={TITLE}>{content}</Card>;
