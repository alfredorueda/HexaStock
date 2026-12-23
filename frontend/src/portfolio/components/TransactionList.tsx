import type { Transaction, TransactionType } from '@/api/types';
import { dateTime, money, number, shares, signedMoney } from '@/shared/format/format';
import { Delta } from '@/shared/ui/Delta';
import { StockMark } from '@/shared/ui/StockMark';
import styles from './components.module.css';

export const TYPE_LABELS: Record<TransactionType, string> = {
  DEPOSIT: 'Deposit',
  WITHDRAWAL: 'Withdrawal',
  PURCHASE: 'Purchase',
  SALE: 'Sale',
};

/** How the cash changed: money in is positive, money out is negative. */
export const cashEffect = (t: Transaction) =>
  t.type === 'DEPOSIT' || t.type === 'SALE' ? t.totalAmount : -t.totalAmount;

const VERBS: Record<TransactionType, string> = {
  DEPOSIT: 'Deposit',
  WITHDRAWAL: 'Withdrawal',
  PURCHASE: 'Bought',
  SALE: 'Sold',
};

type Props = { transactions: Transaction[]; slots: Map<string, number> };

export function TransactionList({ transactions, slots }: Props) {
  return (
    <ul className={styles.transactions}>
      {transactions.map((t) => (
        <li key={t.id}>
          <StockMark slot={t.ticker ? slots.get(t.ticker) : 'cash'} />
          <div className={styles.what}>
            <strong>
              {VERBS[t.type]} {t.ticker && `${number(t.quantity)} ${t.ticker}`}
            </strong>
            <span>
              {dateTime(t.createdAt)}
              {t.unitPrice !== null && (
                <span className={styles.priceNote} title={shares(t.quantity)}>
                  {' '}
                  at {money(t.unitPrice)}
                </span>
              )}
            </span>
          </div>
          <div className={styles.effect}>
            <strong>{signedMoney(cashEffect(t))}</strong>
            {t.type === 'SALE' && (
              <small>
                <Delta value={t.profit} />
              </small>
            )}
          </div>
        </li>
      ))}
    </ul>
  );
}
