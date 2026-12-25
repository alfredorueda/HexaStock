import { type FormEvent, useState } from 'react';
import { useDeposit, useWithdraw } from '@/api/queries';
import type { PortfolioView } from '@/portfolio/pages/PortfolioLayout';
import { cents, money } from '@/shared/format/format';
import { Button } from '@/shared/ui/Button';
import { Field } from '@/shared/ui/Field';
import { ProblemBanner } from '@/shared/ui/States';
import { useToast } from '@/shared/ui/toast';
import { parseAmount } from './input';
import styles from './trade.module.css';

type Props = { side: 'deposit' | 'withdraw'; view: PortfolioView; onDone: () => void };

export function CashForm({ side, view, onDone }: Props) {
  const { id, balance } = view.portfolio;
  const deposit = useDeposit(id);
  const withdraw = useWithdraw(id);
  const change = side === 'deposit' ? deposit : withdraw;
  const toast = useToast();
  const [text, setText] = useState('');
  const [checked, setChecked] = useState(false);

  const amount = parseAmount(text);
  const error =
    checked && amount === null
      ? 'Write an amount such as 250 or 99.50: above zero, and at most twelve digits before the point.'
      : undefined;
  const after = amount === null ? null : cents(side === 'deposit' ? balance + amount : balance - amount);
  const quick = side === 'deposit' ? [500, 1000, 5000, 10000] : [];

  const submit = (event: FormEvent) => {
    event.preventDefault();
    setChecked(true);
    if (amount === null) return;
    change.mutate(amount, {
      onSuccess: () => {
        toast(side === 'deposit' ? `Deposited ${money(amount)}` : `Withdrew ${money(amount)}`);
        onDone();
      },
    });
  };

  return (
    <form className={styles.form} onSubmit={submit} noValidate>
      <Field
        label="Amount"
        prefix="$"
        inputMode="decimal"
        autoComplete="off"
        placeholder="0.00"
        value={text}
        onChange={(event) => setText(event.target.value)}
        error={error}
        data-start
        suffix={
          side === 'withdraw' &&
          balance > 0 && (
            <button type="button" className={styles.chip} onClick={() => setText(balance.toFixed(2))}>
              All
            </button>
          )
        }
      />
      {quick.length > 0 && (
        <div className={styles.chips}>
          {quick.map((value) => (
            <button key={value} type="button" className={styles.chip} onClick={() => setText(String(value))}>
              {money(value).replace('.00', '')}
            </button>
          ))}
        </div>
      )}
      <dl className={styles.summary}>
        <div>
          <dt>Cash now</dt>
          <dd>{money(balance)}</dd>
        </div>
        <div>
          <dt>Cash after</dt>
          <dd>{after === null ? 'Write an amount' : money(after)}</dd>
        </div>
      </dl>
      {after !== null && after < 0 && !change.isError && (
        <p className={styles.warning}>That is {money(-after)} more than the cash in this portfolio.</p>
      )}
      {change.isError && <ProblemBanner error={change.error} />}
      <Button type="submit" look="accent" wide disabled={change.isPending}>
        {side === 'deposit' ? 'Deposit' : 'Withdraw'} {amount !== null && money(amount)}
      </Button>
    </form>
  );
}
