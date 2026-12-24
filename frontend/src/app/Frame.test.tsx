import { act, screen, waitFor } from '@testing-library/react';
import { Route, Routes } from 'react-router';
import { PRICE_REFRESH_MS } from '@/api/queries';
import { OverviewPage } from '@/portfolio/pages/OverviewPage';
import { PortfolioLayout } from '@/portfolio/pages/PortfolioLayout';
import { fakeServer, renderApp } from '@/test/server';
import { deposit, purchase } from '@/test/transactions';
import { Frame } from './Frame';

beforeEach(() => vi.useFakeTimers({ toFake: ['setInterval', 'clearInterval'] }));
afterEach(() => vi.useRealTimers());

it('shows an order that another program has sent, with the cash and the shares together', async () => {
  let bought = false;
  const portfolio = () => ({
    id: 'p1',
    name: 'Savings',
    balance: bought ? 640 : 1000,
    createdAt: '2026-01-01T09:00:00',
  });
  const held = () => (bought ? 13 : 10);
  const movements = [deposit('2026-01-01T09:00:00', 2000), purchase('2026-01-02T09:00:00', 'AAPL', 10, 100)];
  const order = purchase('2026-01-03T09:00:00', 'AAPL', 3, 120);
  fakeServer({
    'GET /api/portfolios': () => ({ body: [portfolio()] }),
    'GET /api/portfolios/p1': () => ({ body: portfolio() }),
    'GET /api/portfolios/p1/holdings': () => ({
      body: [
        {
          ticker: 'AAPL',
          quantity: held(),
          remaining: held(),
          averagePurchasePrice: 100,
          currentPrice: 120,
          unrealizedGain: 200,
          realizedGain: 0,
        },
      ],
    }),
    'GET /api/portfolios/p1/transactions': () => ({ body: bought ? [...movements, order] : movements }),
    'GET /api/portfolios/p1/value-history': { body: [] },
  });
  renderApp(
    <Routes>
      <Route element={<Frame />}>
        <Route path="portfolios/:id" element={<PortfolioLayout />}>
          <Route index element={<OverviewPage />} />
        </Route>
      </Route>
    </Routes>,
    '/portfolios/p1',
  );
  const hero = await screen.findByRole('region', { name: 'Value and allocation' });
  expect(hero).toHaveTextContent('AAPL$1,200.00');

  bought = true;
  act(() => vi.advanceTimersByTime(PRICE_REFRESH_MS));
  await waitFor(() => expect(hero).toHaveTextContent('AAPL$1,560.00'));
  expect(hero).toHaveTextContent('Total value$2,200.00');
});
