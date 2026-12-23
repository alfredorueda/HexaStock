import { fireEvent, screen, waitFor, within } from '@testing-library/react';
import { fakeServer, renderApp } from '@/test/server';
import { deposit, purchase } from '@/test/transactions';
import { PortfoliosPage } from './PortfoliosPage';

const daysAgo = (days: number) => {
  const day = new Date();
  day.setDate(day.getDate() - days);
  return day.toLocaleDateString('sv');
};
const holding = (ticker: string, remaining: number, currentPrice: number, unrealizedGain: number) => ({
  ticker,
  quantity: remaining,
  remaining,
  averagePurchasePrice: 1,
  currentPrice,
  unrealizedGain,
  realizedGain: 0,
});
const past = [
  { date: daysAgo(2), value: 1000, netDeposits: 1000 },
  { date: daysAgo(1), value: 990, netDeposits: 1000 },
];
const portfolio = (id: string, name: string, balance: number) => ({
  id,
  name,
  ownerName: 'Ada',
  balance,
  createdAt: '2026-01-05T10:00:00',
});
const prices = { body: [{ date: daysAgo(3), price: 10 }, { date: daysAgo(1), price: 12 }] }; // prettier-ignore
const two = {
  'GET /api/portfolios': { body: [portfolio('p1', 'Savings', 500), portfolio('p2', 'Trades', 900)] },
  'GET /api/portfolios/p1/holdings': { body: [holding('KO', 5, 120, 100)] },
  'GET /api/portfolios/p2/holdings': { body: [holding('KO', 1, 120, -10)] },
  'GET /api/portfolios/p1/transactions': { body: [deposit('2026-01-05', 1000), purchase('2026-01-06', 'KO', 5, 100)] },
  'GET /api/portfolios/p2/transactions': { body: [deposit('2026-01-05', 1000), purchase('2026-01-06', 'KO', 1, 130)] },
  'GET /api/portfolios/p1/value-history': { body: past },
  'GET /api/portfolios/p2/value-history': { body: past },
  'GET /api/stocks/KO/closing-prices': prices,
};
const text = (element: HTMLElement) => element.textContent;

it('adds everything up, and tells the value of the day that is chosen', async () => {
  fakeServer(two);
  renderApp(<PortfoliosPage />);
  const everything = within(await screen.findByRole('region', { name: 'Everything together' }));
  const slider = await everything.findByRole('slider');
  expect(text(screen.getByRole('region', { name: 'Everything together' }))).toContain('$2,120.00+$90.00gained so far');

  fireEvent.change(slider, { target: { value: '1' } });
  expect(slider).toHaveAttribute('aria-valuetext', expect.stringContaining('$1,980.00'));
  expect(text(screen.getByRole('region', { name: 'Everything together' }))).toContain('−$20.00lost by that day');
  fireEvent.blur(slider);
  expect(everything.getByText('gained so far')).toBeInTheDocument();
});

it('keeps the portfolios in one order, whatever the server sends', async () => {
  const later = { ...portfolio('p3', 'A new one', 0), createdAt: '2026-02-01T10:00:00' };
  const nothing = { body: [] };
  fakeServer({
    ...two,
    'GET /api/portfolios': { body: [later, portfolio('p2', 'Trades', 900), portfolio('p1', 'Savings', 500)] },
    'GET /api/portfolios/p3/holdings': nothing,
    'GET /api/portfolios/p3/transactions': nothing,
    'GET /api/portfolios/p3/value-history': nothing,
  });
  renderApp(<PortfoliosPage />);
  await screen.findByRole('heading', { name: 'Savings' });
  const names = screen.getAllByRole('heading', { level: 2 }).map(text);
  expect(names.slice(0, 3)).toEqual(['Savings', 'Trades', 'A new one']);
});

it('joins the shares of the same stock', async () => {
  fakeServer(two);
  renderApp(<PortfoliosPage />);
  const stocks = within(await screen.findByRole('region', { name: 'Your stocks' }));
  expect(stocks.getAllByRole('listitem')).toHaveLength(1);
  expect(stocks.getByText('$720.00')).toBeInTheDocument();
  expect(stocks.getByText('+14.3%')).toBeInTheDocument();
});

it('does without lines when the provider has no past prices, and does not ask for them by stock', async () => {
  const none = { status: 501, body: { title: 'Price History Unavailable', status: 501 } };
  const calls = fakeServer({
    ...two,
    'GET /api/portfolios/p1/value-history': none,
    'GET /api/portfolios/p2/value-history': none,
  });
  renderApp(<PortfoliosPage />);
  expect(await screen.findByRole('region', { name: 'Your stocks' })).toBeInTheDocument();
  await waitFor(() => expect(calls.filter((call) => call.path.endsWith('/transactions'))).toHaveLength(2));
  expect(screen.queryByRole('slider')).not.toBeInTheDocument();
  expect(calls.some((call) => call.path.includes('/stocks/'))).toBe(false);
});

it('gives no total when the prices of one portfolio do not arrive', async () => {
  fakeServer({
    ...two,
    'GET /api/portfolios/p2/holdings': { status: 503, body: { title: 'External API Error', status: 503 } },
  });
  renderApp(<PortfoliosPage />);
  expect(await screen.findByText(/^in cash\. Prices are not available/)).toBeInTheDocument();
  expect(await screen.findByRole('link', { name: /Savings/ })).toBeInTheDocument();
  expect(screen.queryByRole('region', { name: 'Everything together' })).not.toBeInTheDocument();
  expect(screen.queryByRole('region', { name: 'Your stocks' })).not.toBeInTheDocument();
});
