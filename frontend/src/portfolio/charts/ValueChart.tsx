import { useState } from 'react';
import { Area, ComposedChart, Line, Tooltip, XAxis } from 'recharts';
import { type ValuePoint, gainOf } from '@/portfolio/model/valueHistory';
import { date, money } from '@/shared/format/format';
import { Delta } from '@/shared/ui/Delta';
import { Frame, MARGIN, TICK, grid, moneyAxis } from './TimeCharts';
import { dateAxis } from './axis';
import styles from './charts.module.css';

const LINE = { dot: false, isAnimationActive: false } as const;

/**
 * The value and the money put in. The axis fits the lines, so nothing is filled down to zero: only
 * the gain between them.
 *
 * The figures of the day under the pointer are in a row above the plot, which is also the legend. A
 * floating label would hide the line on a phone. Without a pointer, the row tells today's figures.
 */
export default function ValueChart({ points, height }: { points: ValuePoint[]; height: number }) {
  const [row, setRow] = useState<HTMLElement | null>(null);
  const last = points.at(-1);
  const { ticks, format } = dateAxis(points[0]?.at ?? 0, last?.at ?? 0);
  return (
    <>
      <div ref={setRow} className={styles.dayRow} />
      <Frame label="Value of the portfolio over time" height={height}>
        <ComposedChart data={points} margin={MARGIN}>
          {grid}
          <XAxis
            dataKey="at"
            type="number"
            scale="time"
            domain={['dataMin', 'dataMax']}
            ticks={ticks}
            tickFormatter={format}
            tick={TICK}
            tickLine={false}
            axisLine={{ stroke: 'var(--axis)' }}
            minTickGap={24}
          />
          {moneyAxis(
            points.flatMap((point) => [point.value, point.netDeposits]),
            { zero: false },
          )}
          <Tooltip
            portal={row}
            // Recharts hides the content when nothing is pointed at; here it goes on with today's figures.
            wrapperStyle={{ visibility: 'visible' }}
            cursor={{ stroke: 'var(--axis)' }}
            isAnimationActive={false}
            content={({ active, payload }) => {
              const pointed = active ? (payload[0]?.payload as ValuePoint | undefined) : undefined;
              const shown = pointed ?? last;
              return shown ? <Day point={shown} name={shown === last ? 'Today' : date(shown.at)} /> : null;
            }}
          />
          <Area
            {...LINE}
            dataKey={(point: ValuePoint) => [point.netDeposits, point.value]}
            stroke="none"
            fill="var(--series-1)"
            fillOpacity={0.14}
            activeDot={false}
          />
          <Line
            {...LINE}
            dataKey="netDeposits"
            stroke="var(--ink-3)"
            strokeWidth={1.5}
            strokeDasharray="5 4"
            activeDot={false}
          />
          <Line
            {...LINE}
            dataKey="value"
            stroke="var(--series-1)"
            strokeWidth={2}
            activeDot={{ r: 5, stroke: 'var(--surface)', strokeWidth: 2 }}
          />
        </ComposedChart>
      </Frame>
    </>
  );
}

function Day({ point, name }: { point: ValuePoint; name: string }) {
  return (
    <>
      <p>{name}</p>
      <dl>
        <div>
          <dt data-line="value">Value</dt>
          <dd>{money(point.value)}</dd>
        </div>
        <div>
          <dt data-line="money-in">Money put in</dt>
          <dd>{money(point.netDeposits)}</dd>
        </div>
        <div>
          <dt>Gain</dt>
          <dd>
            <Delta value={gainOf(point)} />
          </dd>
        </div>
      </dl>
    </>
  );
}
