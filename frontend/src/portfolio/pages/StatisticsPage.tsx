import { useMemo, useState } from 'react';
import { ChartCard } from '@/portfolio/charts/ChartCard';
import { CashFlow, FLOW_COLOURS, InvestedCapital, ProfitPerPeriod, ProfitPerSale } from '@/portfolio/charts/TimeCharts';
import {
  type Bucket,
  PERIODS,
  type Period,
  type Sale,
  bucketFor,
  flow,
  investedOverTime,
  periodStart,
  sales,
  summarise,
  within,
} from '@/portfolio/model/statistics';
import { date, dateTime, money, number, percent, signedMoney } from '@/shared/format/format';
import { ButtonLink } from '@/shared/ui/Button';
import { Card } from '@/shared/ui/Card';
import { Delta } from '@/shared/ui/Delta';
import { Segmented } from '@/shared/ui/Segmented';
import { Empty } from '@/shared/ui/States';
import { Figure } from '@/portfolio/components/Figure';
import { usePortfolioView } from './PortfolioLayout';
import styles from './pages.module.css';

const PER: Record<Bucket, string> = { hour: 'hour', day: 'day', month: 'month' };

export default function StatisticsPage() {
  const { transactions } = usePortfolioView();
  const [period, setPeriod] = useState<Period>('all');
  const [now] = useState(() => new Date());

  const stats = useMemo(() => {
    const from = periodStart(period, now);
    const slice = within(transactions, from);
    const bucket = bucketFor(slice);
    const sold = sales(slice);
    return {
      slice,
      bucket,
      sold,
      summary: summarise(sold),
      points: flow(slice, bucket),
      invested: investedOverTime(transactions, from, now),
    };
  }, [transactions, period, now]);

  if (transactions.length === 0) {
    return (
      <Card>
        <Empty
          title="No statistics yet"
          action={
            <ButtonLink to="?do=deposit" look="accent">
              Deposit cash
            </ButtonLink>
          }
        >
          They are worked out from your movements. Deposit, buy and sell, and they fill up.
        </Empty>
      </Card>
    );
  }

  const { bucket, sold, summary, points, invested } = stats;
  const moved = points.some((p) => p.deposits !== 0 || p.withdrawals !== 0);
  return (
    <div className={styles.stack}>
      <div className={styles.filters}>
        <Segmented label="Period" value={period} options={PERIODS} onChange={setPeriod} />
      </div>

      <dl className={styles.figures}>
        <Figure
          label="Realised profit"
          value={<Delta value={summary.realised} />}
          note={`from ${summary.count} ${summary.count === 1 ? 'sale' : 'sales'}`}
        />
        <Figure
          label="Sales with a profit"
          value={summary.count ? percent(summary.winRate) : 'None'}
          note={`${summary.winners} of ${summary.count}`}
        />
        <Figure label="Best sale" value={saleValue(summary.best)} note={saleNote(summary.best)} />
        <Figure label="Worst sale" value={saleValue(summary.worst)} note={saleNote(summary.worst)} />
      </dl>

      {sold.length === 0 ? (
        <Card title="Realised profit">
          <Empty title="No sales in this period">
            A profit is realised when you sell. Until then it is only on paper.
          </Empty>
        </Card>
      ) : (
        <div className={styles.pair}>
          <ChartCard
            title="Realised profit per sale"
            note="What each sale brought in, minus what those shares cost."
            columns={[
              { label: 'Sale' },
              { label: 'Date' },
              { label: 'Brought in', numeric: true },
              { label: 'Cost', numeric: true },
              { label: 'Profit', numeric: true },
            ]}
            rows={[...sold]
              .reverse()
              .map((s) => [
                `${number(s.quantity)} ${s.ticker}`,
                dateTime(s.date),
                money(s.proceeds),
                money(s.cost),
                signedMoney(s.profit),
              ])}
          >
            <ProfitPerSale sales={sold} />
          </ChartCard>
          <ChartCard
            title={`Realised profit per ${PER[bucket]}`}
            note={`All the sales of the same ${PER[bucket]} together.`}
            columns={[
              { label: PER[bucket].replace(/^./, (c) => c.toUpperCase()) },
              { label: 'Sales', numeric: true },
              { label: 'Profit', numeric: true },
            ]}
            rows={points.map((p) => [p.label, p.sales, signedMoney(p.profit)])}
          >
            <ProfitPerPeriod points={points} />
          </ChartCard>
        </div>
      )}

      <div className={styles.pair}>
        {moved ? (
          <ChartCard
            title={`Cash flow per ${PER[bucket]}`}
            note="Money you put in and took out. Buying and selling do not count."
            legend={[
              { label: 'Deposits', colour: FLOW_COLOURS.deposits },
              { label: 'Withdrawals', colour: FLOW_COLOURS.withdrawals },
            ]}
            columns={[
              { label: PER[bucket].replace(/^./, (c) => c.toUpperCase()) },
              { label: 'Deposits', numeric: true },
              { label: 'Withdrawals', numeric: true },
              { label: 'Net', numeric: true },
            ]}
            rows={points.map((p) => [p.label, money(p.deposits), money(p.withdrawals), signedMoney(p.net)])}
          >
            <CashFlow points={points} />
          </ChartCard>
        ) : (
          <Card title="Cash flow">
            <Empty title="No deposits or withdrawals in this period" />
          </Card>
        )}
        {invested.length > 0 ? (
          <ChartCard
            title="Invested capital"
            note="What the shares you held had cost, after each purchase and sale. It is not their market value."
            columns={[{ label: 'From' }, { label: 'Invested', numeric: true }]}
            rows={[...invested].reverse().map((p) => [dateTime(p.at), money(p.invested)])}
          >
            <InvestedCapital points={invested} bucket={bucket} />
          </ChartCard>
        ) : (
          <Card title="Invested capital">
            <Empty title="No shares in this period" />
          </Card>
        )}
      </div>
    </div>
  );
}

const saleValue = (sale: Sale | null) => (sale ? <Delta value={sale.profit} /> : 'None');
const saleNote = (sale: Sale | null) =>
  sale ? `${number(sale.quantity)} ${sale.ticker}, ${date(sale.date)}` : 'no sales yet';
