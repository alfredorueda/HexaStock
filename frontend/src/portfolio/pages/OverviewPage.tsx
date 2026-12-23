import { RefreshCw } from 'lucide-react';
import { useState } from 'react';
import { Link } from 'react-router';
import { TransactionList } from '@/portfolio/components/TransactionList';
import { ValueCard } from '@/portfolio/components/ValueCard';
import { allocation, byDate, isOpen } from '@/portfolio/model/valuation';
import { GainBars } from '@/portfolio/charts/GainBars';
import { Donut } from '@/portfolio/charts/Donut';
import { useUser } from '@/auth/session';
import { clock, greeting, money, percent, signedMoney } from '@/shared/format/format';
import { ButtonLink } from '@/shared/ui/Button';
import { Card } from '@/shared/ui/Card';
import { Delta } from '@/shared/ui/Delta';
import { MovingMoney } from '@/shared/ui/MovingMoney';
import { Empty } from '@/shared/ui/States';
import { StockMark } from '@/shared/ui/StockMark';
import ui from '@/shared/ui/ui.module.css';
import { Figure } from '@/portfolio/components/Figure';
import { type PortfolioView, usePortfolioView } from './PortfolioLayout';
import styles from './pages.module.css';

export function OverviewPage() {
  const view = usePortfolioView();
  const { valuation, positions, transactions, slots } = view;
  if (transactions.length === 0) return <FirstSteps />;

  const open = positions.filter(isOpen);
  const traded = positions.filter((p) => p.realised !== 0).sort((a, b) => b.realised - a.realised);
  const latest = byDate(transactions).reverse().slice(0, 5);
  return (
    <div className={styles.stack}>
      <Hero view={view} />
      <dl className={styles.figures}>
        <Figure
          label="Cash"
          value={<MovingMoney value={valuation.cash} moment={transactions.length} />}
          note="ready to invest or withdraw"
        />
        <Figure
          label="Invested"
          value={<MovingMoney value={valuation.invested} moment={transactions.length} />}
          note="cost of the shares you hold"
        />
        <Figure
          label="Unrealised gain"
          value={<Delta value={valuation.unrealised} />}
          note="if you sold everything now"
        />
        <Figure label="Realised gain" value={<Delta value={valuation.realised} />} note="from past sales" />
      </dl>
      <ValueCard portfolioId={view.portfolio.id} valuation={valuation} />
      <div className={styles.columns}>
        <Card title="Unrealised gain per holding" note="At current prices, against what the shares you hold cost.">
          {open.length > 0 ? (
            <GainBars
              rows={[...open]
                .sort((a, b) => b.unrealised - a.unrealised)
                .map((p) => ({
                  name: p.ticker,
                  value: p.unrealised,
                  ratio: p.unrealisedRatio,
                  slot: slots.get(p.ticker),
                }))}
            />
          ) : (
            <Empty title="No shares right now" action={<ButtonLink to="?do=buy">Buy shares</ButtonLink>}>
              All of this portfolio is in cash.
            </Empty>
          )}
        </Card>
        <Card title="How the total adds up" note="Every dollar is money you put in or a gain.">
          <Ledger view={view} />
        </Card>
        <Card
          title="Latest activity"
          action={
            <Link to="activity" className={ui.link}>
              See all
            </Link>
          }
        >
          <TransactionList transactions={latest} slots={slots} />
        </Card>
        <Card title="Realised gain per stock" note="From the shares already sold.">
          {traded.length > 0 ? (
            <GainBars rows={traded.map((p) => ({ name: p.ticker, value: p.realised, slot: slots.get(p.ticker) }))} />
          ) : (
            <Empty title="No sales yet">A gain becomes real when you sell the shares.</Empty>
          )}
        </Card>
      </div>
    </div>
  );
}

function Hero({ view }: { view: PortfolioView }) {
  const { valuation, positions, slots } = view;
  const user = useUser();
  const [active, setActive] = useState<string | null>(null);
  const slices = allocation(positions, valuation.cash, slots);
  const shown = slices.find((slice) => slice.name === active);
  return (
    <section className={`${styles.hero} on-ink`} aria-label="Value and allocation">
      <div className={styles.heroValue}>
        <p className={styles.greeting}>
          {greeting(new Date())}
          {user && `, ${user.displayName.split(' ')[0]}`}
        </p>
        <p className={styles.heroLabel}>Total value</p>
        <p className={styles.heroNumber}>
          <MovingMoney value={valuation.total} moment={view.transactions.length} />
        </p>
        <p className={styles.heroGain}>
          <Delta value={valuation.unrealised} ratio={valuation.unrealisedRatio} pill />
          <span>on the shares you hold</span>
        </p>
        <div className={styles.heroActions}>
          <ButtonLink to="?do=buy" look="accent">
            Buy
          </ButtonLink>
          <ButtonLink to="?do=sell" look="quiet">
            Sell
          </ButtonLink>
        </div>
        <PriceStatus view={view} />
      </div>
      <div className={styles.heroRing}>
        <Donut slices={slices} active={active} onActivate={setActive}>
          <span className={styles.ringName}>{shown?.name ?? 'In shares'}</span>
          <strong>{percent(shown?.share ?? (valuation.total ? valuation.holdingsValue / valuation.total : 0))}</strong>
        </Donut>
      </div>
      <ul className={styles.heroLegend} aria-label="Allocation of the total value">
        {slices.map((slice) => (
          <li
            key={slice.name}
            data-dimmed={active !== null && active !== slice.name ? '' : undefined}
            onPointerEnter={() => setActive(slice.name)}
            onPointerLeave={() => setActive(null)}
          >
            <StockMark slot={slice.slot} />
            <span>{slice.name}</span>
            <span className={styles.legendMoney}>{money(slice.value)}</span>
            <strong>{percent(slice.share)}</strong>
          </li>
        ))}
      </ul>
    </section>
  );
}

function PriceStatus({ view }: { view: PortfolioView }) {
  return (
    <div className={styles.priceStatus}>
      <button
        type="button"
        onClick={view.refresh}
        aria-label="Update prices now"
        data-spinning={view.refreshing ? '' : undefined}
      >
        <RefreshCw size={15} aria-hidden />
      </button>
      {view.refreshFailed
        ? `Prices could not be updated. Showing those of ${clock(view.pricedAt)}`
        : `Prices from ${clock(view.pricedAt)}`}
    </div>
  );
}

function Ledger({ view }: { view: PortfolioView }) {
  const total = (type: string) =>
    view.transactions.filter((t) => t.type === type).reduce((sum, t) => sum + t.totalAmount, 0);
  const { valuation } = view;
  const withdrawn = total('WITHDRAWAL');
  const gain = valuation.unrealised + valuation.realised;
  return (
    <>
      <dl className={styles.ledger}>
        <div>
          <dt>Deposits</dt>
          <dd>{money(total('DEPOSIT'))}</dd>
        </div>
        {withdrawn > 0 && (
          <div>
            <dt>Withdrawals</dt>
            <dd>{signedMoney(-withdrawn)}</dd>
          </div>
        )}
        <div>
          <dt>Realised gain</dt>
          <dd>{signedMoney(valuation.realised)}</dd>
        </div>
        <div>
          <dt>Unrealised gain</dt>
          <dd>{signedMoney(valuation.unrealised)}</dd>
        </div>
        <div className={styles.ledgerTotal}>
          <dt>Total value</dt>
          <dd>{money(valuation.total)}</dd>
        </div>
      </dl>
      <p className={styles.ledgerNote}>
        {gain >= 0 ? 'Gains' : 'Losses'} so far are {percent(Math.abs(gain) / (total('DEPOSIT') || 1))} of what you
        deposited.
      </p>
    </>
  );
}

function FirstSteps() {
  return (
    <Card>
      <Empty
        title="Start with a deposit"
        action={
          <ButtonLink to="?do=deposit" look="accent">
            Deposit cash
          </ButtonLink>
        }
      >
        Shares are paid with the cash in the portfolio. Add some, then buy your first shares.
      </Empty>
    </Card>
  );
}
