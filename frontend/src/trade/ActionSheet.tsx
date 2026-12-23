import { useState } from 'react';
import type { PortfolioView } from '@/portfolio/pages/PortfolioLayout';
import { Segmented } from '@/shared/ui/Segmented';
import { Sheet } from '@/shared/ui/Sheet';
import { CashForm } from './CashForm';
import { OrderForm } from './OrderForm';
import styles from './trade.module.css';

type Order = { kind: 'order'; side: 'buy' | 'sell'; ticker: string };
type Cash = { kind: 'cash'; side: 'deposit' | 'withdraw' };
export type Action = Order | Cash;

/** The open form is part of the address (?do=buy&ticker=AAPL), so links and the back button work. */
export function actionFrom(params: URLSearchParams): Action | null {
  const what = params.get('do');
  if (what === 'buy' || what === 'sell') return { kind: 'order', side: what, ticker: params.get('ticker') ?? '' };
  if (what === 'deposit' || what === 'withdraw') return { kind: 'cash', side: what };
  return null;
}

type Props = { action: Action; view: PortfolioView; onClose: () => void };

export function ActionSheet({ action, view, onClose }: Props) {
  return action.kind === 'order' ? (
    <OrderSheet action={action} view={view} onClose={onClose} />
  ) : (
    <CashSheet action={action} view={view} onClose={onClose} />
  );
}

function OrderSheet({ action, view, onClose }: Props & { action: Order }) {
  const [side, setSide] = useState(action.side);
  return (
    <Sheet title="Buy or sell shares" onClose={onClose}>
      <div className={styles.switch}>
        <Segmented
          stretch
          label="Order"
          value={side}
          onChange={setSide}
          options={[
            { value: 'buy', label: 'Buy' },
            { value: 'sell', label: 'Sell' },
          ]}
        />
      </div>
      <OrderForm key={side} side={side} initialTicker={action.ticker} view={view} onDone={onClose} />
    </Sheet>
  );
}

function CashSheet({ action, view, onClose }: Props & { action: Cash }) {
  const [side, setSide] = useState(action.side);
  return (
    <Sheet title="Move cash" onClose={onClose}>
      <div className={styles.switch}>
        <Segmented
          stretch
          label="Movement"
          value={side}
          onChange={setSide}
          options={[
            { value: 'deposit', label: 'Deposit' },
            { value: 'withdraw', label: 'Withdraw' },
          ]}
        />
      </div>
      <CashForm key={side} side={side} view={view} onDone={onClose} />
    </Sheet>
  );
}
