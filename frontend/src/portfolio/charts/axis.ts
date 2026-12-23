import { axisMoney } from '@/shared/format/format';

export type Axis = { ticks: number[]; format: (value: number) => string };

const TARGET_STEPS = 4;

/** Round axis marks (1, 2, 2.5 or 5 times a power of ten) that cover the values and always include zero. */
export function niceAxis(values: number[]): Axis {
  const min = Math.min(0, ...values);
  const max = Math.max(0, ...values);
  const rough = (max - min || 1) / TARGET_STEPS;
  const power = 10 ** Math.floor(Math.log10(rough));
  const step = ([1, 2, 2.5, 5, 10].find((n) => n * power >= rough) ?? 10) * power;
  const ticks: number[] = [];
  for (let i = Math.floor(min / step); i <= Math.ceil(max / step); i++) ticks.push(Number((i * step).toPrecision(12)));
  const largest = Math.max(...ticks.map(Math.abs));
  return { ticks, format: (value) => axisMoney(value, largest) };
}
