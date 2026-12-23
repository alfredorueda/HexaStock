import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router';
import { PortfolioLayout } from '@/portfolio/pages/PortfolioLayout';
import { OverviewPage } from '@/portfolio/pages/OverviewPage';
import { deposit, purchase } from '@/test/transactions';
import { fakeServer, renderApp } from '@/test/server';
import { parseAmount, parseShares } from './input';

const portfolio = { id: 'p1', name: 'Savings', balance: 1000, createdAt: '2026-01-01T09:00:00' };
const holding = {
  ticker: 'AAPL',
  quantity: 10,
  remaining: 10,
  averagePurchasePrice: 100,
  currentPrice: 120,
  unrealizedGain: 200,
  realizedGain: 0,
};
const reads = {
  'GET /api/portfolios/p1': { body: portfolio },
  'GET /api/portfolios/p1/holdings': { body: [holding] },
  'GET /api/portfolios/p1/transactions': {
    body: [deposit('2026-01-01T09:00:00', 2000), purchase('2026-01-02T09:00:00', 'AAPL', 10, 100)],
  },
  'GET /api/portfolios/p1/value-history': { body: [] },
  'GET /api/stocks/AAPL': { body: { symbol: 'AAPL', price: 120, time: '2026-01-02T09:00:00Z', currency: 'USD' } },
};

function openAt(query: string) {
  renderApp(
    <Routes>
      <Route path="portfolios/:id" element={<PortfolioLayout />}>
        <Route index element={<OverviewPage />} />
      </Route>
    </Routes>,
    `/portfolios/p1${query}`,
  );
}

describe('what a person types', () => {
  it('is read as an amount of money', () => {
    expect(parseAmount('1,250.50')).toBe(1250.5);
    expect(parseAmount('$ 99')).toBe(99);
    for (const wrong of ['', '0', '-5', '1.234', 'ten', '1e5']) expect(parseAmount(wrong)).toBeNull();
  });

  it('is read as whole shares', () => {
    expect(parseShares(' 12 ')).toBe(12);
    for (const wrong of ['', '0', '-1', '1.5', 'x']) expect(parseShares(wrong)).toBeNull();
  });
});

describe('buying', () => {
  it('never shows a total in which the cash is gone but the shares are missing', async () => {
    let bought = false;
    fakeServer({
      ...reads,
      'POST /api/portfolios/p1/purchases': () => {
        bought = true;
        return {};
      },
      'GET /api/portfolios/p1': () => ({ body: { ...portfolio, balance: bought ? 640 : 1000 } }),
      'GET /api/portfolios/p1/holdings': async () => {
        if (bought) await new Promise((resolve) => setTimeout(resolve, 80));
        return { body: [{ ...holding, remaining: bought ? 13 : 10 }] };
      },
    });
    openAt('?do=buy&ticker=AAPL');
    await userEvent.type(await screen.findByLabelText('Shares'), '3');
    const seen = new Set<string>();
    const watcher = new MutationObserver(() => {
      for (const sum of document.body.textContent?.match(/Total value\$[\d,.]+/g) ?? []) seen.add(sum);
    });
    watcher.observe(document.body, { subtree: true, childList: true, characterData: true });
    await userEvent.click(screen.getByRole('button', { name: 'Buy 3 shares of AAPL' }));
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    watcher.disconnect();
    expect([...seen]).toEqual(['Total value$2,200.00']);
  });

  it('shows the price and the cost, sends the order and closes', async () => {
    const calls = fakeServer({ ...reads, 'POST /api/portfolios/p1/purchases': {} });
    openAt('?do=buy&ticker=AAPL');
    await userEvent.type(await screen.findByLabelText('Shares'), '3');
    expect(await screen.findByText('$360.00')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Buy 3 shares of AAPL' }));

    expect(await screen.findByText('Bought 3 shares of AAPL')).toBeInTheDocument();
    expect(calls.find((c) => c.method === 'POST')?.body).toEqual({ ticker: 'AAPL', quantity: 3 });
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
  });

  it('shows what the server answers when it refuses, and keeps the form', async () => {
    const detail = 'Insufficient funds to buy 90 shares of AAPL';
    fakeServer({
      ...reads,
      'POST /api/portfolios/p1/purchases': { status: 409, body: { title: 'Insufficient Funds', status: 409, detail } },
    });
    openAt('?do=buy&ticker=AAPL');
    await userEvent.type(await screen.findByLabelText('Shares'), '90');
    await userEvent.click(screen.getByRole('button', { name: /^Buy 90/ }));

    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('Insufficient Funds');
    expect(alert).toHaveTextContent(detail);
    expect(screen.getByLabelText('Shares')).toHaveValue('90');
  });

  it('asks for what is missing before sending anything', async () => {
    const calls = fakeServer(reads);
    openAt('?do=buy');
    await userEvent.click(await screen.findByRole('button', { name: 'Buy' }));
    expect(screen.getByText(/Write a ticker/)).toBeInTheDocument();
    expect(screen.getByText(/Write a whole number/)).toBeInTheDocument();
    expect(screen.getByLabelText('Stock')).toHaveAccessibleDescription(/Write a ticker/);
    expect(calls.some((c) => c.method === 'POST')).toBe(false);
  });
});

describe('selling', () => {
  it('ends with a receipt of the sale', async () => {
    fakeServer({
      ...reads,
      'POST /api/portfolios/p1/sales': {
        body: { portfolioId: 'p1', ticker: 'AAPL', quantity: 4, proceeds: 480, costBasis: 400, profit: 80 },
      },
    });
    openAt('?do=sell&ticker=AAPL');
    await userEvent.type(await screen.findByLabelText('Shares'), '4');
    await userEvent.click(screen.getByRole('button', { name: 'Sell 4 shares of AAPL' }));
    expect(await screen.findByText('You sold 4 shares of AAPL')).toBeInTheDocument();
    expect(screen.getByText('+$80.00 (+20.0%)')).toBeInTheDocument();
  });
});

describe('withdrawing', () => {
  it('warns when the amount is more than the cash', async () => {
    fakeServer(reads);
    openAt('?do=withdraw');
    await userEvent.type(await screen.findByLabelText('Amount'), '1200');
    expect(screen.getByText('That is $200.00 more than the cash in this portfolio.')).toBeInTheDocument();
  });
});

describe('a portfolio that cannot be shown', () => {
  it('says that it does not exist, and leads to the ones that do', async () => {
    const missing = { status: 404, body: { title: 'Portfolio Not Found', status: 404, detail: 'No portfolio p1' } };
    fakeServer({
      'GET /api/portfolios/p1': missing,
      'GET /api/portfolios/p1/holdings': missing,
      'GET /api/portfolios/p1/transactions': missing,
    });
    openAt('');
    expect(await screen.findByText('This portfolio is not here')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Go to your portfolios' })).toHaveAttribute('href', '/');
    expect(screen.queryByRole('button', { name: 'Try again' })).not.toBeInTheDocument();
  });

  it('says that the application is not answering', async () => {
    fakeServer({});
    openAt('');
    expect(await screen.findByText('HexaStock is not answering')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Try again' })).toBeInTheDocument();
  });
});
