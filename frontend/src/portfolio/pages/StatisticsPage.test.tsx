import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router';
import { fakeServer, renderApp } from '@/test/server';
import { deposit, purchase, sale } from '@/test/transactions';
import { PortfolioLayout } from './PortfolioLayout';
import StatisticsPage from './StatisticsPage';

const holding = {
  ticker: 'KO',
  quantity: 10,
  remaining: 6,
  averagePurchasePrice: 70,
  currentPrice: 70,
  unrealizedGain: 0,
  realizedGain: 20,
};
const past = [
  deposit('2026-01-05T09:00:00', 1000),
  purchase('2026-01-05T10:00:00', 'KO', 10, 70),
  sale('2026-01-06T10:00:00', 'KO', 4, 75, 20),
];
const portfolio = { id: 'p1', name: 'Savings', balance: 600, createdAt: '2026-01-05T09:00:00' };
const reads = {
  'GET /api/portfolios/p1': { body: portfolio },
  'GET /api/portfolios/p1/holdings': { body: [holding] },
  'GET /api/portfolios/p1/transactions': { body: past },
  'GET /api/stocks/KO': { body: { symbol: 'KO', price: 70, time: '2026-03-10T09:00:00Z', currency: 'USD' } },
};
const open = () =>
  renderApp(
    <Routes>
      <Route path="portfolios/:id" element={<PortfolioLayout />}>
        <Route path="statistics" element={<StatisticsPage />} />
      </Route>
    </Routes>,
    '/portfolios/p1/statistics',
  );

beforeEach(() => vi.useFakeTimers({ toFake: ['Date'], now: new Date(2026, 2, 10, 10, 0) }));
afterEach(() => vi.useRealTimers());

it('does not deny the sales that are outside the chosen period', async () => {
  fakeServer(reads);
  open();
  expect(await screen.findAllByText('4 KO, Jan 6, 2026')).toHaveLength(2);
  await userEvent.click(screen.getByRole('radio', { name: '30 days' }));
  expect(screen.getAllByText('no sales in this period')).toHaveLength(2);
});

it('ends the invested capital now, also after an order made from this page', async () => {
  let bought = false;
  fakeServer({
    ...reads,
    'POST /api/portfolios/p1/purchases': () => {
      vi.setSystemTime(new Date(2026, 2, 10, 10, 6));
      bought = true;
      return {};
    },
    'GET /api/portfolios/p1': () => ({ body: { ...portfolio, balance: bought ? 530 : 600 } }),
    'GET /api/portfolios/p1/holdings': () => ({
      body: [bought ? { ...holding, quantity: 11, remaining: 7 } : holding],
    }),
    'GET /api/portfolios/p1/transactions': () => ({
      body: bought ? [...past, purchase('2026-03-10T10:05:00', 'KO', 1, 70)] : past,
    }),
  });
  open();
  const card = within(await screen.findByRole('region', { name: 'Invested capital' }));
  await userEvent.click(card.getByRole('button', { name: 'Show table' }));
  await userEvent.click(screen.getByText('Buy or sell', { selector: 'a' }));
  const sheet = within(screen.getByRole('dialog'));
  await userEvent.click(sheet.getByRole('button', { name: 'KO' }));
  await userEvent.type(sheet.getByLabelText('Shares'), '1');
  await userEvent.click(sheet.getByRole('button', { name: 'Buy 1 share of KO' }));
  await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
  const rows = card.getAllByRole('row').map((row) => row.textContent);
  expect(rows.slice(1, 3)).toEqual(['Mar 10, 2026, 10:06$490.00', 'Mar 10, 2026, 10:05$490.00']);
});
