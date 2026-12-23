import { Link } from 'react-router';
import type { ClosingValue, Holding, Portfolio, Transaction } from '@/api/types';
import { Donut } from '@/portfolio/charts/Donut';
import { periodStart } from '@/portfolio/model/statistics';
import { allocation, colourSlots, toPosition, valuate } from '@/portfolio/model/valuation';
import { inPeriod, valueOverTime } from '@/portfolio/model/valueHistory';
import { money } from '@/shared/format/format';
import { Delta } from '@/shared/ui/Delta';
import { Loading, Skeleton } from '@/shared/ui/States';
import { StockMark } from '@/shared/ui/StockMark';
import { Amount } from './Amount';
import { GainLine } from './GainLine';
import styles from './home.module.css';

type Props = {
  portfolio: Portfolio;
  holdings: Holding[] | undefined;
  failed: boolean;
  transactions: Transaction[] | undefined;
  history: ClosingValue[] | undefined;
  now: Date;
};

/** A portfolio at a glance: what it is made of, and how its gain has moved. */
export function PortfolioCard({ portfolio, holdings, failed, transactions, history, now }: Props) {
  const positions = holdings?.map(toPosition);
  const valuation = positions && valuate(portfolio.balance, positions);
  const gain = valuation ? valuation.unrealised + valuation.realised : 0;
  // The colours come from the transactions. Until they are here, the ring would be grey and then change.
  const slices = positions && transactions ? allocation(positions, portfolio.balance, colourSlots(transactions)) : [];
  const points = valuation && history ? valueOverTime(history, now, valuation) : [];
  return (
    <Link to={`/portfolios/${portfolio.id}`} className={styles.card}>
      <div className={styles.cardText}>
        <h2>{portfolio.name}</h2>
        {valuation ? (
          <>
            <p className={styles.cardValue}>
              <Amount value={valuation.total} />
            </p>
            {positions.length > 0 ? (
              <p>
                <Delta value={gain} /> so far
              </p>
            ) : (
              <p>{valuation.total > 0 ? 'All in cash' : 'Empty for now'}</p>
            )}
          </>
        ) : failed ? (
          <>
            <p className={styles.cardValue}>{money(portfolio.balance)}</p>
            <p>in cash. Prices are not available, so shares are not counted.</p>
          </>
        ) : (
          <Loading>
            <Skeleton height={72} />
          </Loading>
        )}
      </div>
      {slices.length > 0 && (
        <>
          <div className={styles.cardRing}>
            <Donut slices={slices} active={null} />
          </div>
          <ul className={styles.names} aria-label="What is in it">
            {slices.map((slice) => (
              <li key={slice.name}>
                <StockMark slot={slice.slot} />
                {slice.name}
              </li>
            ))}
          </ul>
        </>
      )}
      {points.length > 1 && <GainLine points={inPeriod(points, periodStart('12m', now)).shown} />}
    </Link>
  );
}
