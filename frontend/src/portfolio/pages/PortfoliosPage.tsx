import { Plus } from 'lucide-react';
import { type FormEvent, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router';
import {
  useCreatePortfolio,
  useHoldingsOfAll,
  usePortfolios,
  useTransactionsOfAll,
  useValueHistoryOfAll,
} from '@/api/queries';
import { HomeHero } from '@/portfolio/home/HomeHero';
import { PortfolioCard } from '@/portfolio/home/PortfolioCard';
import { StockMap } from '@/portfolio/home/StockMap';
import home from '@/portfolio/home/home.module.css';
import { historyOfAll, stocksOfAll } from '@/portfolio/model/together';
import { agree, summarize, toPosition, valuate } from '@/portfolio/model/valuation';
import { valueOverTime } from '@/portfolio/model/valueHistory';
import { Button, ButtonLink } from '@/shared/ui/Button';
import { Card } from '@/shared/ui/Card';
import { Field } from '@/shared/ui/Field';
import { Sheet } from '@/shared/ui/Sheet';
import { Empty, Failure, Loading, ProblemBanner, Skeleton } from '@/shared/ui/States';
import { useToast } from '@/shared/ui/toast';
import { useCloseForm } from './useCloseForm';
import styles from './pages.module.css';

export function PortfoliosPage() {
  const portfolios = usePortfolios();
  const ids = portfolios.data?.map((p) => p.id) ?? [];
  const holdings = useHoldingsOfAll(ids);
  const transactions = useTransactionsOfAll(ids);
  const histories = useValueHistoryOfAll(ids);
  const [params] = useSearchParams();
  const close = useCloseForm();
  const now = new Date();

  // Without prices after an order, the balance is new and the shares are old. Those count as not loaded.
  const current = holdings.map((query, i) => {
    const balance = portfolios.data?.[i]?.balance ?? 0;
    const usable = query.data && (!query.isError || agree(balance, query.data, transactions[i]?.data ?? []));
    return usable ? query.data : undefined;
  });
  // A total that leaves a portfolio out would be wrong, so it waits until every one is loaded.
  const positions = current.map((loaded) => loaded?.map(toPosition)).filter((loaded) => loaded !== undefined);
  const complete = positions.length === ids.length;
  const all = summarize(positions.map((loaded, i) => valuate(portfolios.data?.[i]?.balance ?? 0, loaded)));
  const past = histories.map((query) => query.data).filter((loaded) => loaded !== undefined);
  // The same for the past. If a part of it does not come, the page does without the line.
  const points =
    past.length === ids.length
      ? valueOverTime(historyOfAll(past), now, all)
      : histories.some((query) => query.isError)
        ? []
        : undefined;
  const stocks = complete ? stocksOfAll(positions.flat()) : [];
  const outdated = holdings.filter((query) => query.isRefetchError).map((query) => query.dataUpdatedAt);
  const newPortfolio = (
    <ButtonLink to="?do=create" look="primary">
      <Plus size={18} aria-hidden />
      New portfolio
    </ButtonLink>
  );

  return (
    <>
      <header className={styles.portfolioHead}>
        <h1>Portfolios</h1>
        {ids.length > 0 && newPortfolio}
      </header>
      {portfolios.isPending && (
        <Loading>
          <Skeleton height={380} />
        </Loading>
      )}
      {portfolios.isError && !portfolios.data && (
        <Card>
          <Failure error={portfolios.error} onRetry={() => void portfolios.refetch()} />
        </Card>
      )}
      {portfolios.data?.length === 0 && (
        <Card>
          <Empty title="Create your first portfolio" action={newPortfolio}>
            A portfolio holds cash and shares. Start one, deposit some cash and buy at the current price.
          </Empty>
        </Card>
      )}
      {portfolios.data && ids.length > 0 && (
        <div className={styles.stack}>
          {complete ? (
            all.total > 0 && (
              <HomeHero
                all={all}
                points={points}
                now={now}
                pricesOf={outdated.length > 0 ? Math.min(...outdated) : undefined}
              />
            )
          ) : holdings.some((query) => query.isError) ? null : (
            <Loading>
              <Skeleton height={380} />
            </Loading>
          )}
          <ul className={home.cards}>
            {portfolios.data.map((portfolio, i) => (
              <li key={portfolio.id}>
                <PortfolioCard
                  portfolio={portfolio}
                  holdings={current[i]}
                  failed={holdings[i]?.isError ?? false}
                  transactions={transactions[i]?.data}
                  history={histories[i]?.data}
                  now={now}
                />
              </li>
            ))}
          </ul>
          {stocks.length > 0 && <StockMap stocks={stocks} pastKnown={(points?.length ?? 0) > 0} now={now} />}
        </div>
      )}
      {params.get('do') === 'create' && <CreateSheet onClose={close} />}
    </>
  );
}

function CreateSheet({ onClose }: { onClose: () => void }) {
  const create = useCreatePortfolio();
  const navigate = useNavigate();
  const toast = useToast();
  const [name, setName] = useState('');
  const [checked, setChecked] = useState(false);
  const error = checked && !name.trim() ? 'Write a name, so you can tell your portfolios apart.' : undefined;

  const submit = (event: FormEvent) => {
    event.preventDefault();
    setChecked(true);
    if (!name.trim()) return;
    create.mutate(name.trim(), {
      onSuccess: (portfolio) => {
        toast(`Portfolio ${portfolio.name} created`);
        void navigate(`/portfolios/${portfolio.id}`, { replace: true });
      },
    });
  };

  return (
    <Sheet title="New portfolio" onClose={onClose}>
      <form className={styles.form} onSubmit={submit} noValidate>
        <Field
          label="Portfolio name"
          value={name}
          onChange={(event) => setName(event.target.value)}
          error={error}
          hint="Such as Savings, or the goal it is for."
          autoComplete="off"
          maxLength={60}
          data-start
        />
        {create.isError && <ProblemBanner error={create.error} />}
        <Button type="submit" look="accent" wide disabled={create.isPending}>
          {create.isPending ? 'Creating portfolio' : 'Create portfolio'}
        </Button>
      </form>
    </Sheet>
  );
}
