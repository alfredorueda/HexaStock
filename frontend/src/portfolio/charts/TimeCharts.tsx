import type { ReactElement, ReactNode } from 'react';
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  ReferenceLine,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import type { Bucket, FlowPoint, InvestedPoint, Sale } from '@/portfolio/model/statistics';
import { date, dateTime, money, shares, signedMoney, time } from '@/shared/format/format';
import { niceAxis } from './axis';
import styles from './charts.module.css';

const HEIGHT = 260;
export const MARGIN = { top: 8, right: 14, bottom: 0, left: 0 };
export const TICK = { fill: 'var(--ink-2)', fontSize: 12.5 };
const HOVER = { fill: 'var(--ink)', fillOpacity: 0.05 };

const gainFill = (value: number) => (value < 0 ? 'var(--loss-fill)' : 'var(--gain-fill)');

export const grid = <CartesianGrid vertical={false} stroke="var(--grid)" />;
const zeroLine = <ReferenceLine y={0} stroke="var(--axis)" />;

/** Recharts looks for its own components among the children, so this returns one instead of wrapping it. */
export function moneyAxis(values: number[], options?: { zero: boolean }) {
  const { ticks, format } = niceAxis(values, options);
  return (
    <YAxis
      ticks={ticks}
      domain={[ticks[0] ?? 0, ticks.at(-1) ?? 0]}
      tickFormatter={format}
      tick={TICK}
      tickLine={false}
      axisLine={false}
      width={58}
    />
  );
}

export function Frame({
  children,
  label,
  height = HEIGHT,
}: {
  children: ReactElement;
  label: string;
  height?: number;
}) {
  return (
    <div role="group" aria-label={label}>
      <ResponsiveContainer width="100%" height={height}>
        {children}
      </ResponsiveContainer>
    </div>
  );
}

type Line = { label: string; value: string; colour?: string };

function Readout({ title, lines, children }: { title: string; lines: Line[]; children?: ReactNode }) {
  return (
    <div className={styles.tooltip}>
      <p>{title}</p>
      <dl>
        {lines.map((line) => (
          <div key={line.label}>
            <dt>
              {line.colour && <span style={{ background: line.colour }} aria-hidden />}
              {line.label}
            </dt>
            <dd>{line.value}</dd>
          </div>
        ))}
      </dl>
      {children}
    </div>
  );
}

/** Recharts passes the hovered row inside "payload"; this keeps that detail in one place. */
function readout<Row>(render: (row: Row) => ReactNode) {
  return (props: { active?: boolean; payload?: readonly { payload?: unknown }[] }) => {
    const row = props.payload?.[0]?.payload;
    return props.active && row ? render(row as Row) : null;
  };
}

export function ProfitPerSale({ sales }: { sales: Sale[] }) {
  return (
    <Frame label="Realised profit of each sale">
      <BarChart data={sales} margin={MARGIN}>
        {grid}
        <XAxis
          dataKey="id"
          tickFormatter={(id: string) => sales.find((sale) => sale.id === id)?.ticker ?? ''}
          tick={TICK}
          tickLine={false}
          axisLine={false}
          minTickGap={2}
        />
        {moneyAxis(sales.map((sale) => sale.profit))}
        {zeroLine}
        <Tooltip
          cursor={HOVER}
          isAnimationActive={false}
          content={readout<Sale>((sale) => (
            <Readout
              title={`${sale.ticker}, ${dateTime(sale.date)}`}
              lines={[
                { label: 'Profit', value: signedMoney(sale.profit), colour: gainFill(sale.profit) },
                { label: 'Sold', value: shares(sale.quantity) },
                { label: 'Brought in', value: money(sale.proceeds) },
                { label: 'Had cost', value: money(sale.cost) },
              ]}
            />
          ))}
        />
        <Bar dataKey="profit" maxBarSize={24} radius={[4, 4, 0, 0]} isAnimationActive={false}>
          {sales.map((sale) => (
            <Cell key={sale.id} fill={gainFill(sale.profit)} />
          ))}
        </Bar>
      </BarChart>
    </Frame>
  );
}

const flowAxis = <XAxis dataKey="label" tick={TICK} tickLine={false} axisLine={false} minTickGap={14} />;

export function ProfitPerPeriod({ points }: { points: FlowPoint[] }) {
  return (
    <Frame label="Realised profit per period">
      <BarChart data={points} margin={MARGIN}>
        {grid}
        {flowAxis}
        {moneyAxis(points.map((point) => point.profit))}
        {zeroLine}
        <Tooltip
          cursor={HOVER}
          isAnimationActive={false}
          content={readout<FlowPoint>((point) => (
            <Readout
              title={point.label}
              lines={[
                { label: 'Profit', value: signedMoney(point.profit), colour: gainFill(point.profit) },
                { label: 'Sales', value: String(point.sales) },
              ]}
            />
          ))}
        />
        <Bar dataKey="profit" maxBarSize={24} radius={[4, 4, 0, 0]} isAnimationActive={false}>
          {points.map((point) => (
            <Cell key={point.start} fill={gainFill(point.profit)} />
          ))}
        </Bar>
      </BarChart>
    </Frame>
  );
}

export const FLOW_COLOURS = { deposits: 'var(--series-1)', withdrawals: 'var(--series-2)' };

export function CashFlow({ points }: { points: FlowPoint[] }) {
  return (
    <Frame label="Deposits and withdrawals per period">
      <BarChart data={points} margin={MARGIN} stackOffset="sign">
        {grid}
        {flowAxis}
        {moneyAxis(points.flatMap((point) => [point.deposits, point.withdrawals]))}
        {zeroLine}
        <Tooltip
          cursor={HOVER}
          isAnimationActive={false}
          content={readout<FlowPoint>((point) => (
            <Readout
              title={point.label}
              lines={[
                { label: 'Deposits', value: money(point.deposits), colour: FLOW_COLOURS.deposits },
                { label: 'Withdrawals', value: money(point.withdrawals), colour: FLOW_COLOURS.withdrawals },
                { label: 'Net', value: signedMoney(point.net) },
              ]}
            />
          ))}
        />
        <Bar
          dataKey="deposits"
          stackId="cash"
          fill={FLOW_COLOURS.deposits}
          maxBarSize={24}
          radius={[4, 4, 0, 0]}
          isAnimationActive={false}
        />
        <Bar
          dataKey="withdrawals"
          stackId="cash"
          fill={FLOW_COLOURS.withdrawals}
          maxBarSize={24}
          radius={[4, 4, 0, 0]}
          isAnimationActive={false}
        />
      </BarChart>
    </Frame>
  );
}

export function InvestedCapital({ points, bucket }: { points: InvestedPoint[]; bucket: Bucket }) {
  const tick = (at: number) => (bucket === 'hour' ? time(at) : date(at).replace(/, \d+$/, ''));
  return (
    <Frame label="Invested capital over time">
      <AreaChart data={points} margin={MARGIN}>
        {grid}
        <XAxis
          dataKey="at"
          type="number"
          scale="time"
          domain={['dataMin', 'dataMax']}
          tickFormatter={tick}
          tick={TICK}
          tickLine={false}
          axisLine={{ stroke: 'var(--axis)' }}
          minTickGap={36}
        />
        {moneyAxis(points.map((point) => point.invested))}
        <Tooltip
          cursor={{ stroke: 'var(--axis)' }}
          isAnimationActive={false}
          content={readout<InvestedPoint>((point) => (
            <Readout
              title={dateTime(point.at)}
              lines={[{ label: 'Invested', value: money(point.invested), colour: 'var(--series-1)' }]}
            />
          ))}
        />
        <Area
          dataKey="invested"
          type="stepAfter"
          stroke="var(--series-1)"
          strokeWidth={2}
          fill="var(--series-1)"
          fillOpacity={0.1}
          dot={false}
          activeDot={{ r: 5, stroke: 'var(--surface)', strokeWidth: 2 }}
          isAnimationActive={false}
        />
      </AreaChart>
    </Frame>
  );
}
