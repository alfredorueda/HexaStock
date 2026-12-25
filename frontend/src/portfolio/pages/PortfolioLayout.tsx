import { ArrowLeftRight, ChartColumn, ChartPie, History, Layers } from 'lucide-react';
import { useState } from 'react';
import { Link, NavLink, Outlet, useLocation, useOutletContext, useParams, useSearchParams } from 'react-router';
import { problemOf } from '@/api/problem';
import { useHoldings, usePortfolio, useTransactions } from '@/api/queries';
import type { Holding, Portfolio, Transaction } from '@/api/types';
import { type Position, type Valuation, agree, colorSlots, toPosition, valuate } from '@/portfolio/model/valuation';
import { ActionSheet, actionFrom } from '@/trade/ActionSheet';
import { ButtonLink } from '@/shared/ui/Button';
import { Card } from '@/shared/ui/Card';
import { Empty, Failure, Loading, Skeleton } from '@/shared/ui/States';
import { useCloseForm } from './useCloseForm';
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
  { to: '', label: 'Overview', Icon: ChartPie },
  { to: 'holdings', label: 'Holdings', Icon: Layers },
  { to: 'activity', label: 'Activity', Icon: History },
  { to: 'statistics', label: 'Statistics', Icon: ChartColumn },
];

/** Loads one portfolio and gives the same figures to its four pages, so they can never disagree. */
export function PortfolioLayout() {
  const { id = '' } = useParams();
  return <LoadedPortfolio key={id} id={id} />;
}

type Loaded = { portfolio: Portfolio; holdings: Holding[]; transactions: Transaction[]; pricedAt: number };

function LoadedPortfolio({ id }: { id: string }) {
  const portfolio = usePortfolio(id);
  const holdings = useHoldings(id);
  const transactions = useTransactions(id);
  const queries = [portfolio, holdings, transactions];
  const [shown, setShown] = useState<Loaded | null>(null);

  // After a trade the cash, the shares and the history arrive one by one, and the shares do not arrive while
  // there are no prices. A mixture of old and new would give a wrong total, so the page keeps the last three
  // answers that belong together.
  if (portfolio.data && holdings.data && transactions.data) {
    const latest = {
      portfolio: portfolio.data,
      holdings: holdings.data,
      transactions: transactions.data,
      pricedAt: holdings.dataUpdatedAt,
    };
    const arrived = !queries.some((query) => query.isFetching);
    const allNew = arrived && !queries.some((query) => query.isError);
    const together =
      allNew || ((arrived || shown === null) && agree(latest.portfolio.balance, latest.holdings, latest.transactions));
    if (together && !sameAs(shown, latest)) setShown(latest);
  }

  // To try again would not bring it back, so the way out is the list of the ones that exist.
  if (queries.some((query) => query.error && problemOf(query.error).status === 404)) return <Gone />;

  if (shown) {
    const positions = shown.holdings.map(toPosition);
    const view: PortfolioView = {
      portfolio: shown.portfolio,
      positions,
      valuation: valuate(shown.portfolio.balance, positions),
      transactions: shown.transactions,
      slots: colorSlots(shown.transactions),
      pricedAt: shown.pricedAt,
      refreshing: holdings.isFetching,
      refreshFailed: queries.some((query) => query.isRefetchError),
      refresh: () => queries.forEach((query) => void query.refetch()),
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

function Gone() {
  return (
    <Card>
      <Empty title="This portfolio is not here" action={<ButtonLink to="/">Go to your portfolios</ButtonLink>}>
        It may be an old address, or a portfolio of somebody else.
      </Empty>
    </Card>
  );
}

const sameAs = (a: Loaded | null, b: Loaded) =>
  a !== null && (Object.keys(b) as (keyof Loaded)[]).every((key) => a[key] === b[key]);

function PortfolioFrame({ view }: { view: PortfolioView }) {
  const base = `/portfolios/${view.portfolio.id}`;
  const [params] = useSearchParams();
  const action = actionFrom(params);
  const { pathname } = useLocation();
  // The first card of the overview has its own buttons to buy and sell.
  const ordersAbove = pathname !== base || view.transactions.length === 0;
  const close = useCloseForm();

  return (
    <>
      <header className={styles.portfolioHead}>
        <h1>{view.portfolio.name}</h1>
        <div className={styles.headActions}>
          <ButtonLink to="?do=deposit" look="quiet">
            Move cash
          </ButtonLink>
          {ordersAbove && (
            <ButtonLink to="?do=buy" look="primary" className={styles.headOrder}>
              Buy or sell
            </ButtonLink>
          )}
        </div>
      </header>

      <nav className={styles.tabs} aria-label={`Pages of ${view.portfolio.name}`}>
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
