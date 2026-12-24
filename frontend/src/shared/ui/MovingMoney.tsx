import { useEffect, useRef } from 'react';
import { cents, money } from '@/shared/format/format';

const DURATION_MS = 700;

type Props = {
  value: number;
  /** Changes with every trade or cash movement. A new price alone does not move the figure. */
  moment: number;
};

/** A sum of money that counts to its new value after a trade, so the eye finds what has changed. */
export function MovingMoney({ value, moment }: Props) {
  const text = useRef<HTMLSpanElement>(null);
  const before = useRef({ value, moment });

  useEffect(() => {
    const from = before.current;
    before.current = { value, moment };
    const element = text.current;
    if (!element) return;
    // An animation leaves its own text in the element, so the figure is written first in every case.
    element.textContent = money(value);
    const still = matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (still || from.moment === moment || from.value === value) return;

    let start: number | undefined;
    const step = (now: number) => {
      start ??= now;
      const progress = Math.min((now - start) / DURATION_MS, 1);
      const eased = 1 - (1 - progress) ** 3;
      element.textContent = money(cents(from.value + (value - from.value) * eased));
      if (progress < 1) frame = requestAnimationFrame(step);
    };
    let frame = requestAnimationFrame(step);
    return () => cancelAnimationFrame(frame);
  }, [value, moment]);

  return <span ref={text}>{money(value)}</span>;
}
