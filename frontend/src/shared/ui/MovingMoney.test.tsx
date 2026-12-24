import { act, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import { MovingMoney } from './MovingMoney';

beforeEach(() => vi.useFakeTimers());
afterEach(() => vi.useRealTimers());

const pass = (ms: number) => act(() => vi.advanceTimersByTime(ms));

it('counts to the new value after a trade', () => {
  const { rerender } = render(<MovingMoney value={1000} moment={1} />);
  rerender(<MovingMoney value={500} moment={2} />);
  pass(200);
  const halfway = Number(screen.getByText(/^\$/).textContent?.replace(/[$,]/g, ''));
  expect(halfway).toBeLessThan(1000);
  expect(halfway).toBeGreaterThan(500);
  pass(1000);
  expect(screen.getByText('$500.00')).toBeInTheDocument();
});

it('shows a new price at once, without movement', () => {
  const { rerender } = render(<MovingMoney value={1000} moment={1} />);
  rerender(<MovingMoney value={1012.5} moment={1} />);
  expect(screen.getByText('$1,012.50')).toBeInTheDocument();
});

it('shows a new price after the movement of a trade has ended', () => {
  const { rerender } = render(<MovingMoney value={1000} moment={1} />);
  rerender(<MovingMoney value={500} moment={2} />);
  pass(1000);
  rerender(<MovingMoney value={520} moment={2} />);
  expect(screen.getByText('$520.00')).toBeInTheDocument();
});

it('shows a new price that arrives in the middle of the movement', () => {
  const { rerender } = render(<MovingMoney value={1000} moment={1} />);
  rerender(<MovingMoney value={500} moment={2} />);
  pass(200);
  rerender(<MovingMoney value={520} moment={2} />);
  pass(1000);
  expect(screen.getByText('$520.00')).toBeInTheDocument();
});

it('does not move for people who ask for less motion', () => {
  vi.stubGlobal('matchMedia', () => ({ matches: true }));
  const { rerender } = render(<MovingMoney value={1000} moment={1} />);
  rerender(<MovingMoney value={500} moment={2} />);
  pass(50);
  expect(screen.getByText('$500.00')).toBeInTheDocument();
  vi.stubGlobal('matchMedia', () => ({ matches: false, addEventListener: () => undefined }));
});
