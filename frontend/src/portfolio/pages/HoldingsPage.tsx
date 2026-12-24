import { ArrowDown, ArrowUp } from 'lucide-react';
import { useState } from 'react';
import { type Position, hasSales, isOpen } from '@/portfolio/model/valuation';
import { companyName } from '@/marketdata/tickers';
import { money, number, shares } from '@/shared/format/format';
import { ButtonLink } from '@/shared/ui/Button';
import { Card } from '@/shared/ui/Card';
import { Delta } from '@/shared/ui/Delta';
import { Empty } from '@/shared/ui/States';
import { StockMark } from '@/shared/ui/StockMark';
import { usePortfolioView } from './PortfolioLayout';
import styles from './pages.module.css';

type SortKey = 'ticker' | 'shares' | 'price' | 'cost' | 'value' | 'unrealized' | 'realized';

const COLUMNS: { key: SortKey; label: string }[] = [
  { key: 'ticker', label: 'Stock' },
  { key: 'shares', label: 'Shares' },
  { key: 'price', label: 'Price' },
  { key: 'cost', label: 'Cost' },
  { key: 'value', label: 'Value' },
  { key: 'unrealized', label: 'Unrealized gain' },
  { key: 'realized', label: 'Realized gain' },
];

const compare = (key: SortKey) => (a: Position, b: Position) =>
  key === 'ticker' ? a.ticker.localeCompare(b.ticker) : a[key] - b[key];

export function HoldingsPage() {
  const { positions, slots } = usePortfolioView();
  const [sort, setSort] = useState<{ key: SortKey; down: boolean }>({ key: 'value', down: true });
  const sorted = [...positions].sort((a, b) => compare(sort.key)(a, b) * (sort.down ? -1 : 1));
  const open = sorted.filter(isOpen);
  const sold = sorted.filter((p) => !isOpen(p));

  if (positions.length === 0) {
    return (
      <Card>
        <Empty
          title="No shares yet"
          action={
            <ButtonLink to="?do=buy" look="accent">
              Buy shares
            </ButtonLink>
          }
        >
          The stocks you buy appear here, with their price, value and gain.
        </Empty>
      </Card>
    );
  }

  const chooseSort = (key: SortKey) => setSort({ key, down: sort.key === key ? !sort.down : key !== 'ticker' });

  return (
    <div className={styles.stack}>
      <Card title="Shares you hold" note="Cost is what these shares were bought for, oldest sold first.">
        {open.length === 0 ? (
          <Empty title="No shares right now" action={<ButtonLink to="?do=buy">Buy shares</ButtonLink>} />
        ) : (
          <table className={styles.holdings}>
            <thead>
              <tr>
                {COLUMNS.map(({ key, label }) => {
                  const active = sort.key === key;
                  const Arrow = sort.down ? ArrowDown : ArrowUp;
                  return (
                    <th key={key} scope="col" aria-sort={active ? (sort.down ? 'descending' : 'ascending') : undefined}>
                      <button type="button" onClick={() => chooseSort(key)}>
                        {label}
                        <Arrow size={14} aria-hidden style={{ visibility: active ? 'visible' : 'hidden' }} />
                      </button>
                    </th>
                  );
                })}
                <th scope="col">
                  <span className="sr-only">Actions</span>
                </th>
              </tr>
            </thead>
            <tbody>
              {open.map((p) => (
                <tr key={p.ticker}>
                  <th scope="row">
                    <span className={styles.stock}>
                      <StockMark slot={slots.get(p.ticker)} />
                      <span>
                        {p.ticker}
                        <small>{companyName(p.ticker)}</small>
                      </span>
                    </span>
                  </th>
                  <td data-label="Shares">{number(p.shares)}</td>
                  <td data-label="Price">{money(p.price)}</td>
                  <td data-label="Cost">{money(p.cost)}</td>
                  <td data-label="Value">
                    <strong>{money(p.value)}</strong>
                  </td>
                  <td data-label="Unrealized gain">
                    <Delta value={p.unrealized} ratio={p.unrealizedRatio} />
                  </td>
                  <td data-label="Realized gain">
                    {hasSales(p) ? <Delta value={p.realized} /> : <span className="muted">None</span>}
                  </td>
                  <td className={styles.rowActions}>
                    <ButtonLink look="quiet" to={`?do=buy&ticker=${p.ticker}`} aria-label={`Buy ${p.ticker}`}>
                      Buy
                    </ButtonLink>
                    <ButtonLink look="quiet" to={`?do=sell&ticker=${p.ticker}`} aria-label={`Sell ${p.ticker}`}>
                      Sell
                    </ButtonLink>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </Card>
      {sold.length > 0 && (
        <Card title="Sold completely" note="You no longer hold these stocks. Their gains are final.">
          <ul className={styles.soldList}>
            {sold.map((p) => (
              <li key={p.ticker}>
                <StockMark slot={slots.get(p.ticker)} />
                <strong>{p.ticker}</strong>
                <span className="muted">{shares(p.sharesBought)} bought and sold</span>
                <Delta value={p.realized} />
              </li>
            ))}
          </ul>
        </Card>
      )}
    </div>
  );
}
