import { ArrowDownRight, ArrowUpRight, Minus } from 'lucide-react';
import { signedMoney, signedPercent } from '@/shared/format/format';
import styles from './ui.module.css';

type Props = { value: number; ratio?: number; pill?: boolean };

/** A gain or a loss. The arrow and the sign say the same as the colour. */
export function Delta({ value, ratio, pill }: Props) {
  const direction = value > 0 ? 'up' : value < 0 ? 'down' : 'flat';
  const Icon = { up: ArrowUpRight, down: ArrowDownRight, flat: Minus }[direction];
  return (
    <span className={[styles.delta, styles[direction], pill && styles.pill].filter(Boolean).join(' ')}>
      <Icon size={16} strokeWidth={2.4} aria-hidden />
      {signedMoney(value)}
      {ratio !== undefined && ` (${signedPercent(ratio)})`}
    </span>
  );
}
