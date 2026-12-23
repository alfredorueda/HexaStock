import { Plus } from 'lucide-react';
import { type FormEvent, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router';
import { useCreatePortfolio, useHoldingsOfAll, usePortfolios } from '@/api/queries';
import type { Holding, Portfolio } from '@/api/types';
import { isOpen, summarise, toPosition, valuate } from '@/portfolio/model/valuation';
import { date, money, percent } from '@/shared/format/format';
import { Button, ButtonLink } from '@/shared/ui/Button';
import { Card } from '@/shared/ui/Card';
import { Delta } from '@/shared/ui/Delta';
import { Field } from '@/shared/ui/Field';
import { Sheet } from '@/shared/ui/Sheet';
import { Empty, Failure, Loading, ProblemBanner, Skeleton } from '@/shared/ui/States';
import { useToast } from '@/shared/ui/toast';
import { Figure } from '@/portfolio/components/Figure';
import styles from './pages.module.css';

export function PortfoliosPage() {
  const portfolios = usePortfolios();
  const holdings = useHoldingsOfAll(portfolios.data?.map((p) => p.id) ?? []);
  const [params, setParams] = useSearchParams();
  const valuations = portfolios.data?.map((p, i) => {
    const loaded = holdings[i]?.data;
    return loaded && valuate(p.balance, loaded.map(toPosition));
  });
  // A total that leaves a portfolio out would be wrong, so it waits until every one is loaded.
  const together =
    valuations && valuations.length > 1 && valuations.every((v) => v !== undefined) ? summarise(valuations) : null;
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
        {portfolios.data && portfolios.data.length > 0 && newPortfolio}
      </header>
      {portfolios.isPending && (
        <Loading>
          <div className={styles.portfolioGrid}>
            <Skeleton height={196} />
            <Skeleton height={196} />
            <Skeleton height={196} />
          </div>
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
      {together && (
        <dl className={`${styles.figures} ${styles.together}`}>
          <Figure label="Total value" value={money(together.total)} note={`in ${portfolios.data?.length} portfolios`} />
          <Figure label="Cash" value={money(together.cash)} note="ready to invest or withdraw" />
          <Figure
            label="Unrealised gain"
            value={<Delta value={together.unrealised} />}
            note="if you sold everything now"
          />
          <Figure label="Realised gain" value={<Delta value={together.realised} />} note="from past sales" />
        </dl>
      )}
      <ul className={styles.portfolioGrid}>
        {portfolios.data?.map((portfolio, i) => (
          <li key={portfolio.id}>
            <PortfolioCard portfolio={portfolio} holdings={holdings[i]?.data} failed={holdings[i]?.isError ?? false} />
          </li>
        ))}
      </ul>
      {params.get('do') === 'create' && <CreateSheet onClose={() => setParams({}, { replace: true })} />}
    </>
  );
}

type CardProps = { portfolio: Portfolio; holdings: Holding[] | undefined; failed: boolean };

function PortfolioCard({ portfolio, holdings, failed }: CardProps) {
  const positions = holdings?.map(toPosition);
  const valuation = positions && valuate(portfolio.balance, positions);
  const count = positions?.filter(isOpen).length ?? 0;
  const inShares = valuation?.total ? valuation.holdingsValue / valuation.total : 0;
  return (
    <Link to={`/portfolios/${portfolio.id}`} className={styles.portfolioCard}>
      <h2>{portfolio.name}</h2>
      {valuation ? (
        <>
          <p className={styles.cardValue}>{money(valuation.total)}</p>
          <p>
            {valuation.invested > 0 ? (
              <Delta value={valuation.unrealised} ratio={valuation.unrealisedRatio} />
            ) : (
              'All in cash'
            )}
          </p>
          <div className={styles.split} aria-hidden>
            <span style={{ width: `${inShares * 100}%` }} />
          </div>
          <p className={styles.cardFoot}>
            <span>
              {count === 0 ? 'No shares' : `${percent(inShares)} in ${count} ${count === 1 ? 'stock' : 'stocks'}`}
            </span>
            <span>Since {date(portfolio.createdAt)}</span>
          </p>
        </>
      ) : failed ? (
        <>
          <p className={styles.cardValue}>{money(portfolio.balance)}</p>
          <p>in cash. Prices are not available, so shares are not counted.</p>
        </>
      ) : (
        <Loading>
          <Skeleton height={86} />
        </Loading>
      )}
    </Link>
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
