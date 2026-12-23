import { useState } from 'react';
import type { Transaction, TransactionType } from '@/api/types';
import { TYPE_LABELS, cashEffect } from '@/portfolio/components/TransactionList';
import { PERIODS, type Period, periodStart, within } from '@/portfolio/model/statistics';
import { byDate } from '@/portfolio/model/valuation';
import { date, money, number, signedMoney, time } from '@/shared/format/format';
import { Button, ButtonLink } from '@/shared/ui/Button';
import { Card } from '@/shared/ui/Card';
import { Delta } from '@/shared/ui/Delta';
import { Segmented } from '@/shared/ui/Segmented';
import { Select } from '@/shared/ui/Select';
import { Empty } from '@/shared/ui/States';
import { StockMark } from '@/shared/ui/StockMark';
import { usePortfolioView } from './PortfolioLayout';
import styles from './pages.module.css';

const TYPES: { value: TransactionType | 'ALL'; label: string }[] = [
  { value: 'ALL', label: 'All' },
  { value: 'PURCHASE', label: 'Purchases' },
  { value: 'SALE', label: 'Sales' },
  { value: 'DEPOSIT', label: 'Deposits' },
  { value: 'WITHDRAWAL', label: 'Withdrawals' },
];

const PAGE = 40;

export function ActivityPage() {
  const { transactions, slots } = usePortfolioView();
  const [type, setType] = useState<TransactionType | 'ALL'>('ALL');
  const [ticker, setTicker] = useState('');
  const [period, setPeriod] = useState<Period>('all');
  const [limit, setLimit] = useState(PAGE);
  const [now] = useState(() => new Date());

  if (transactions.length === 0) {
    return (
      <Card>
        <Empty
          title="Nothing has happened yet"
          action={
            <ButtonLink to="?do=deposit" look="accent">
              Deposit cash
            </ButtonLink>
          }
        >
          Every deposit, withdrawal, purchase and sale will be listed here.
        </Empty>
      </Card>
    );
  }

  const matching = byDate(within(transactions, periodStart(period, now)))
    .filter((t) => (type === 'ALL' || t.type === type) && (ticker === '' || t.ticker === ticker))
    .reverse();
  const clear = () => {
    setType('ALL');
    setTicker('');
    setPeriod('all');
  };

  return (
    <div className={styles.stack}>
      <div className={styles.filters}>
        <Segmented label="Type" value={type} options={TYPES} onChange={setType} />
        <Select label="Stock" value={ticker} onChange={setTicker}>
          <option value="">All stocks</option>
          {[...slots.keys()].sort().map((t) => (
            <option key={t}>{t}</option>
          ))}
        </Select>
        <Select label="Period" value={period} onChange={(value) => setPeriod(value as Period)}>
          {PERIODS.map((p) => (
            <option key={p.value} value={p.value}>
              {p.label}
            </option>
          ))}
        </Select>
      </div>
      <Card title={matching.length === 1 ? '1 movement' : `${number(matching.length)} movements`}>
        {matching.length === 0 ? (
          <Empty
            title="No movements match these filters"
            action={
              <Button look="quiet" onClick={clear}>
                Clear filters
              </Button>
            }
          />
        ) : (
          <History transactions={matching.slice(0, limit)} slots={slots} />
        )}
        {matching.length > limit && (
          <Button look="quiet" wide onClick={() => setLimit(limit + PAGE)}>
            Show {Math.min(PAGE, matching.length - limit)} more
          </Button>
        )}
      </Card>
    </div>
  );
}

function History({ transactions, slots }: { transactions: Transaction[]; slots: Map<string, number> }) {
  return (
    <table className={styles.history}>
      <thead>
        <tr>
          <th scope="col">Date</th>
          <th scope="col">Movement</th>
          <th scope="col">Shares</th>
          <th scope="col">Price</th>
          <th scope="col">Cash</th>
          <th scope="col">Realised gain</th>
        </tr>
      </thead>
      <tbody>
        {transactions.map((t) => (
          <tr key={t.id}>
            <td className={styles.when}>
              {date(t.createdAt)} <small>{time(t.createdAt)}</small>
            </td>
            <th scope="row">
              <span className={styles.stock}>
                <StockMark slot={t.ticker ? slots.get(t.ticker) : 'cash'} />
                <span>
                  {TYPE_LABELS[t.type]} {t.ticker}
                </span>
              </span>
            </th>
            <td className={styles.sharesCell}>
              {t.ticker && (
                <>
                  {number(t.quantity)}
                  <span className={styles.phoneOnly}> × {t.unitPrice !== null && money(t.unitPrice)}</span>
                </>
              )}
            </td>
            <td className={styles.wideOnly}>{t.unitPrice !== null && money(t.unitPrice)}</td>
            <td className={styles.cashCell}>{signedMoney(cashEffect(t))}</td>
            <td className={styles.gainCell}>{t.type === 'SALE' && <Delta value={t.profit} />}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
