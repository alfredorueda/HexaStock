import { ArrowLeftRight, ChartColumn, Hexagon, History, Layers } from 'lucide-react';
import { Link, NavLink, Outlet, useLocation, useOutletContext, useParams, useSearchParams } from 'react-router';
import { useHoldings, usePortfolio, useTransactions } from '@/api/queries';
import type { Portfolio, Transaction } from '@/api/types';
import { type Position, type Valuation, colourSlots, toPosition, valuate } from '@/portfolio/model/valuation';
import { ActionSheet, actionFrom } from '@/trade/ActionSheet';
import { ButtonLink } from '@/shared/ui/Button';
import { Card } from '@/shared/ui/Card';
import { Failure, Loading, Skeleton } from '@/shared/ui/States';
import styles from './pages.module.css';

export type PortfolioView = {
  portfolio: Portfolio;
  positions: Position[];
  valuation: Valuation;
  transactions: Transaction[];
  slots: Map<string, number>;
  pricedAt: number;
  refreshing: boolean;
  refreshFailed: boolean;
  refresh: () => void;
};

export const usePortfolioView = () => useOutletContext<PortfolioView>();

const TABS = [
  { to: '', label: 'Overview', Icon: Hexagon },
  { to: 'holdings', label: 'Holdings', Icon: Layers },
  { to: 'activity', label: 'Activity', Icon: History },
  { to: 'statistics', label: 'Statistics', Icon: ChartColumn },
];

/** Loads one portfolio and gives the same figures to its four pages, so they can never disagree. */
export function PortfolioLayout() {
  const { id = '' } = useParams();
  const portfolio = usePortfolio(id);
  const holdings = useHoldings(id);
  const transactions = useTransactions(id);
  const queries = [portfolio, holdings, transactions];

  if (portfolio.data && holdings.data && transactions.data) {
    const positions = holdings.data.map(toPosition);
    const view: PortfolioView = {
      portfolio: portfolio.data,
      positions,
      valuation: valuate(portfolio.data.balance, positions),
      transactions: transactions.data,
      slots: colourSlots(transactions.data),
      pricedAt: holdings.dataUpdatedAt,
      refreshing: holdings.isFetching,
      refreshFailed: holdings.isRefetchError || portfolio.isRefetchError,
      refresh: () => void holdings.refetch(),
    };
    return <PortfolioFrame view={view} />;
  }

  const failed = queries.find((query) => query.isError);
  if (failed) {
    return (
      <Card>
        <Failure
          error={failed.error}
          onRetry={() => queries.forEach((query) => query.isError && void query.refetch())}
        />
      </Card>
    );
  }
  return (
    <Loading>
      <div className={styles.stack}>
        <Skeleton width={220} height={34} />
        <Skeleton height={320} />
        <Skeleton height={104} />
        <Skeleton height={260} />
      </div>
    </Loading>
  );
}

function PortfolioFrame({ view }: { view: PortfolioView }) {
  const base = `/portfolios/${view.portfolio.id}`;
  const [params, setParams] = useSearchParams();
  const action = actionFrom(params);
  const { pathname } = useLocation();
  const close = () => setParams({}, { replace: true });

  return (
    <>
      <header className={styles.portfolioHead}>
        <h1>{view.portfolio.ownerName}</h1>
        <div className={styles.headActions}>
          <ButtonLink to="?do=deposit" look="quiet">
            Move cash
          </ButtonLink>
          <ButtonLink to="?do=buy" look="primary">
            Buy or sell
          </ButtonLink>
        </div>
      </header>

      <nav className={styles.tabs} aria-label={`Pages of ${view.portfolio.ownerName}`}>
        {TABS.map(({ to, label, Icon }, i) => (
          <NavLink key={label} to={to ? `${base}/${to}` : base} end style={{ order: i < 2 ? i : i + 1 }}>
            <Icon size={21} strokeWidth={1.9} aria-hidden />
            {label}
          </NavLink>
        ))}
        <Link to={`${pathname}?do=buy`} className={styles.tradeTab}>
          <span>
            <ArrowLeftRight size={22} aria-hidden />
          </span>
          <span className="sr-only">Buy or sell</span>
        </Link>
      </nav>

      <Outlet context={view} />
      {action && <ActionSheet key={action.kind} action={action} view={view} onClose={close} />}
    </>
  );
}
