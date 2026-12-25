import { type FormEvent, useState } from 'react';
import { useBuy, useQuote, useSell } from '@/api/queries';
import type { SaleReceipt } from '@/api/types';
import { problemOf } from '@/api/problem';
import { SUGGESTED, companyName, isTicker } from '@/marketdata/tickers';
import type { PortfolioView } from '@/portfolio/pages/PortfolioLayout';
import { isOpen } from '@/portfolio/model/valuation';
import { cents, clock, money, shares } from '@/shared/format/format';
import { Button } from '@/shared/ui/Button';
import { Delta } from '@/shared/ui/Delta';
import { Field } from '@/shared/ui/Field';
import { ProblemBanner } from '@/shared/ui/States';
import { StockMark } from '@/shared/ui/StockMark';
import { useToast } from '@/shared/ui/toast';
import { parseShares } from './input';
import { useDebounced } from './useDebounced';
import styles from './trade.module.css';

/** Longer than the pause between two keys, and short enough not to be noticed. */
const TYPING_MS = 300;

type Props = { side: 'buy' | 'sell'; initialTicker: string; view: PortfolioView; onDone: () => void };

export function OrderForm({ side, initialTicker, view, onDone }: Props) {
  const { portfolio, positions, slots } = view;
  const buy = useBuy(portfolio.id);
  const sell = useSell(portfolio.id);
  const order = side === 'buy' ? buy : sell;
  const toast = useToast();

  const [ticker, setTicker] = useState(initialTicker);
  const [text, setText] = useState('');
  const [checked, setChecked] = useState(false);

  // Typing "AAPL" should not ask for the prices of A, AA and AAP on the way.
  const asked = useDebounced(ticker, TYPING_MS);
  const quote = useQuote(asked);
  const current = quote.data?.symbol === ticker ? quote.data : null;
  const price = current?.price ?? null;
  const held = positions.find((p) => p.ticker === ticker)?.shares ?? 0;
  const quantity = parseShares(text);
  const amount = price === null || quantity === null ? null : cents(price * quantity);
  // In whole cents: 6.85 / 1.37 is a little less than 5 in binary fractions.
  const affordable = price === null ? 0 : Math.floor(Math.round(portfolio.balance * 100) / Math.round(price * 100));

  const choices =
    side === 'sell'
      ? positions.filter(isOpen).map((p) => p.ticker)
      : [...new Set([...positions.filter(isOpen).map((p) => p.ticker), ...SUGGESTED.map((s) => s.ticker)])].slice(
          0,
          10,
        );

  const tickerError = checked && !isTicker(ticker) ? 'Write a ticker of one to five letters, such as AAPL.' : undefined;
  const quantityError =
    checked && quantity === null ? 'Write a whole number of shares, without commas, from 1 to 999999999.' : undefined;

  const submit = (event: FormEvent) => {
    event.preventDefault();
    setChecked(true);
    if (!isTicker(ticker) || quantity === null) return;
    const body = { ticker, quantity };
    if (side === 'sell') return sell.mutate(body);
    buy.mutate(body, {
      onSuccess: () => {
        toast(`Bought ${shares(quantity)} of ${ticker}`);
        onDone();
      },
    });
  };

  if (sell.isSuccess) return <Receipt receipt={sell.data} onDone={onDone} />;

  const all = Math.min(side === 'buy' ? affordable : held, 999_999_999);
  return (
    <form className={styles.form} onSubmit={submit} noValidate>
      <div>
        <Field
          label="Stock"
          value={ticker}
          onChange={(event) => setTicker(event.target.value.toUpperCase().trim())}
          placeholder="Ticker, such as AAPL"
          autoComplete="off"
          autoCapitalize="characters"
          spellCheck={false}
          maxLength={5}
          error={tickerError}
          data-start={initialTicker === '' ? '' : undefined}
          suffix={<span className={styles.company}>{companyName(ticker)}</span>}
        />
        <div
          className={styles.chips}
          role="group"
          aria-label={side === 'sell' ? 'Stocks you hold' : 'Suggested stocks'}
        >
          {choices.map((choice) => (
            <button
              key={choice}
              type="button"
              className={styles.chip}
              aria-pressed={choice === ticker}
              onClick={() => setTicker(choice)}
            >
              {slots.has(choice) && <StockMark slot={slots.get(choice)} />}
              {choice}
            </button>
          ))}
          {choices.length === 0 && <p className="muted">You hold no shares to sell.</p>}
        </div>
      </div>

      <div className={styles.quote} aria-live="polite">
        <div>
          <span>Price now</span>
          <strong>{price !== null ? money(price) : isTicker(ticker) ? '—' : 'Choose a stock'}</strong>
        </div>
        {current && <small>{clock(current.time)}</small>}
        {quote.isError && asked === ticker && <small className={styles.warning}>{problemOf(quote.error).title}</small>}
      </div>

      <Field
        label="Shares"
        inputMode="numeric"
        autoComplete="off"
        placeholder="0"
        value={text}
        onChange={(event) => setText(event.target.value)}
        error={quantityError}
        data-start={initialTicker === '' ? undefined : ''}
        hint={
          ticker &&
          (side === 'sell'
            ? `You hold ${shares(held)} of ${ticker}.`
            : price !== null && `Your cash pays for up to ${shares(affordable)}.`)
        }
        suffix={
          all > 0 && (
            <button type="button" className={styles.chip} onClick={() => setText(String(all))}>
              {side === 'buy' ? 'Max' : 'All'}
            </button>
          )
        }
      />

      <dl className={styles.summary}>
        <div>
          <dt>{side === 'buy' ? 'You pay about' : 'You receive about'}</dt>
          <dd>{amount === null ? '—' : money(amount)}</dd>
        </div>
        <div>
          <dt>Cash after</dt>
          <dd>
            {amount === null
              ? money(portfolio.balance)
              : money(portfolio.balance + (side === 'buy' ? -amount : amount))}
          </dd>
        </div>
      </dl>
      <p className={styles.note}>
        The order runs at the price of that moment, which may differ slightly from this one.
      </p>

      {!order.isError && side === 'buy' && amount !== null && amount > portfolio.balance && (
        <p className={styles.warning}>That is {money(amount - portfolio.balance)} more than your cash.</p>
      )}
      {!order.isError && side === 'sell' && quantity !== null && isTicker(ticker) && quantity > held && (
        <p className={styles.warning}>You hold only {shares(held)}.</p>
      )}
      {order.isError && <ProblemBanner error={order.error} />}
      <Button type="submit" look="accent" wide disabled={order.isPending}>
        {side === 'buy' ? 'Buy' : 'Sell'} {quantity !== null && shares(quantity)}{' '}
        {quantity !== null && isTicker(ticker) && `of ${ticker}`}
      </Button>
    </form>
  );
}

function Receipt({ receipt, onDone }: { receipt: SaleReceipt; onDone: () => void }) {
  return (
    <div className={styles.form} role="status">
      <div className={styles.receiptHead}>
        <p>
          You sold {shares(receipt.quantity)} of {receipt.ticker}
        </p>
        <strong>{money(receipt.proceeds)}</strong>
        <Delta value={receipt.profit} ratio={receipt.costBasis ? receipt.profit / receipt.costBasis : 0} pill />
      </div>
      <dl className={styles.summary}>
        <div>
          <dt>Brought in</dt>
          <dd>{money(receipt.proceeds)}</dd>
        </div>
        <div>
          <dt>Those shares had cost</dt>
          <dd>{money(receipt.costBasis)}</dd>
        </div>
      </dl>
      <p className={styles.note}>
        The oldest shares are sold first (FIFO), so the cost is that of the first ones you bought.
      </p>
      <Button wide onClick={onDone} autoFocus>
        Done
      </Button>
    </div>
  );
}
