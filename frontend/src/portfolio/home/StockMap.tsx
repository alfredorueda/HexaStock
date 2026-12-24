import type { CSSProperties } from 'react';
import { ArrowDownRight, ArrowUpRight, Minus } from 'lucide-react';
import { companyName, isTicker } from '@/marketdata/tickers';
import { useClosingPricesOfAll } from '@/api/queries';
import { type Tile, line, tiles } from '@/portfolio/charts/geometry';
import type { Stock } from '@/portfolio/model/together';
import { money, signedPercent } from '@/shared/format/format';
import { Card } from '@/shared/ui/Card';
import styles from './home.module.css';

/** A gain or a loss of this size has the full color; beyond it, the color stays. */
const FULL = 0.2;
const PRICE_DAYS = 90;

type Props = {
  stocks: Stock[];
  /** False if the provider of prices does not know the past: then there is no reason to ask for it stock by stock. */
  pastKnown: boolean;
  now: Date;
};

/** Every stock as a tile: its size is the money in it and its color is what it has gained or lost. */
export function StockMap({ stocks, pastKnown, now }: Props) {
  const tickers = pastKnown ? stocks.map((stock) => stock.ticker).filter(isTicker) : [];
  const prices = useClosingPricesOfAll(tickers, isoDay(now, PRICE_DAYS), isoDay(now, 1));
  const drawn = prices.some(({ data }) => data && data.length > 1);
  const values = stocks.map((stock) => stock.value);
  // One layout per shape of the box. The style sheet picks one, so nothing is measured in the browser.
  const wide = tiles(values, 4);
  const narrow = tiles(values, 0.8);
  return (
    <Card
      title="Your stocks"
      note={`The larger the tile, the more money in it. Green has gained and red has lost.${
        drawn ? ` The line is the price in the last ${PRICE_DAYS} days.` : ''
      }`}
    >
      <ul className={styles.map}>
        {stocks.map((stock, i) => {
          const past = prices[tickers.indexOf(stock.ticker)]?.data;
          const Icon = stock.ratio > 0 ? ArrowUpRight : stock.ratio < 0 ? ArrowDownRight : Minus;
          return (
            <li key={stock.ticker} style={{ ...place('wide', wide[i]), ...place('narrow', narrow[i]), '--i': i }}>
              <div data-loss={stock.ratio < 0 ? '' : undefined} style={{ '--strength': strength(stock.ratio) }}>
                {past && past.length > 1 && <PriceLine prices={past.map((day) => day.price)} />}
                <strong>{stock.ticker}</strong>
                <span className={styles.company}>
                  <span>{companyName(stock.ticker)}</span>
                  <span>{money(stock.value)}</span>
                </span>
                <span className={styles.tileGain}>
                  <Icon size={15} strokeWidth={2.4} aria-hidden />
                  {signedPercent(stock.ratio)}
                </span>
              </div>
            </li>
          );
        })}
      </ul>
    </Card>
  );
}

function PriceLine({ prices }: { prices: number[] }) {
  const path = line(prices, Math.min(...prices), Math.max(...prices));
  return (
    <svg className={styles.priceLine} viewBox="0 0 100 100" preserveAspectRatio="none" aria-hidden>
      <path d={path} />
    </svg>
  );
}

/** Any gain is clearly green and any loss clearly red; from there on, more is stronger. */
const strength = (ratio: number) =>
  ratio === 0 ? '0%' : `${Math.round(40 + 60 * Math.min(Math.abs(ratio) / FULL, 1))}%`;

/** The Swedish format is the ISO one, but in local time. */
const isoDay = (now: Date, daysAgo: number) => {
  const day = new Date(now);
  day.setDate(day.getDate() - daysAgo);
  return day.toLocaleDateString('sv');
};

const place = (shape: string, tile: Tile | undefined): CSSProperties =>
  tile
    ? {
        [`--${shape}-x`]: `${tile.x}%`,
        [`--${shape}-y`]: `${tile.y}%`,
        [`--${shape}-width`]: `${tile.width}%`,
        [`--${shape}-height`]: `${tile.height}%`,
      }
    : {};
