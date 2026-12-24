import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Link, Route, Routes } from 'react-router';
import { PortfolioLayout } from '@/portfolio/pages/PortfolioLayout';
import { OverviewPage } from '@/portfolio/pages/OverviewPage';
import { PortfoliosPage } from '@/portfolio/pages/PortfoliosPage';
import { clock } from '@/shared/format/format';
import { deposit, purchase, sale } from '@/test/transactions';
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
    <>
      <Link to="/">All portfolios</Link>
      <Routes>
        <Route index element={<PortfoliosPage />} />
        <Route path="portfolios/:id" element={<PortfolioLayout />}>
          <Route index element={<OverviewPage />} />
        </Route>
      </Routes>
    </>,
    `/portfolios/p1${query}`,
  );
}

describe('what a person types', () => {
  it('is read as an amount of money', () => {
    expect(parseAmount('1,250.50')).toBe(1250.5);
    expect(parseAmount('$ 99')).toBe(99);
    expect(parseAmount('1,250')).toBe(1250);
    expect(parseAmount('999,999,999,999.99')).toBe(999_999_999_999.99);
    for (const wrong of ['', '0', '-5', '1.234', 'ten', '1e5', '1000000000000']) expect(parseAmount(wrong)).toBeNull();
  });

  it('may have a decimal comma, and is never read as much more', () => {
    expect(parseAmount('99,50')).toBe(99.5);
    expect(parseAmount('1,5')).toBe(1.5);
    expect(parseAmount('1 250,50')).toBe(1250.5);
    for (const unclear of ['1.250,50', '1,25,50', '12,5000', ',50', '0,500']) expect(parseAmount(unclear)).toBeNull();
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

  /** Buys three shares at $120. From then on there are no prices, until `prices.fail` is false again. */
  async function buyWithoutPrices() {
    const prices = { fail: false };
    let bought = false;
    const movements = reads['GET /api/portfolios/p1/transactions'].body;
    const now = () => (bought ? { ...portfolio, balance: 640 } : portfolio);
    fakeServer({
      ...reads,
      'POST /api/portfolios/p1/purchases': () => {
        bought = prices.fail = true;
        return {};
      },
      'GET /api/portfolios': () => ({ body: [now()] }),
      'GET /api/portfolios/p1': () => ({ body: now() }),
      'GET /api/portfolios/p1/transactions': () => ({
        body: bought ? [...movements, purchase('2026-01-03T09:00:00', 'AAPL', 3, 120)] : movements,
      }),
      'GET /api/portfolios/p1/holdings': () =>
        prices.fail
          ? { status: 503, body: { title: 'External API Error', status: 503 } }
          : { body: [bought ? { ...holding, quantity: 13, remaining: 13 } : holding] },
    });
    openAt('?do=buy&ticker=AAPL');
    await userEvent.type(await screen.findByLabelText('Shares'), '3');
    await userEvent.click(screen.getByRole('button', { name: 'Buy 3 shares of AAPL' }));
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    return prices;
  }
  const hero = () => screen.getByRole('region', { name: 'Value and allocation' });

  it('keeps the figures from before the order while there are no prices, and says so', async () => {
    const prices = await buyWithoutPrices();
    expect(await screen.findByText(/^Prices could not be updated/)).toBeInTheDocument();
    expect(hero()).toHaveTextContent('Total value$2,200.00');
    expect(screen.getByText('How the total adds up').closest('section')).toHaveTextContent('Total value$2,200.00');

    prices.fail = false;
    await userEvent.click(screen.getByRole('button', { name: 'Update prices now' }));
    expect(await screen.findByText(/^Updated at/)).toBeInTheDocument();
    expect(screen.getByRole('list', { name: 'Allocation of the total value' })).toHaveTextContent('AAPL$1,560.00');
  });

  it('gives no wrong total on the other pages either', async () => {
    await buyWithoutPrices();
    await userEvent.click(screen.getByRole('link', { name: 'All portfolios' }));
    const card = await screen.findByRole('link', { name: /^Savings/ });
    expect(card).toHaveTextContent('$640.00in cash. Prices are not available');
    expect(screen.queryByRole('region', { name: 'Everything together' })).not.toBeInTheDocument();
    await userEvent.click(card);
    expect(await screen.findByText('External API Error')).toBeInTheDocument();
    expect(screen.queryByText('Total value')).not.toBeInTheDocument();
  });

  it('asks for one price when a ticker is typed, not for one per letter', async () => {
    const calls = fakeServer(reads);
    openAt('?do=buy');
    await userEvent.type(await screen.findByLabelText('Stock'), 'aapl');
    // The time is that of the price: the server may have asked for it some minutes ago.
    expect(await screen.findByText(clock('2026-01-02T09:00:00Z'))).toBeInTheDocument();
    expect(calls.map((call) => call.path).filter((path) => path.startsWith('/api/stocks'))).toEqual([
      '/api/stocks/AAPL',
    ]);
  });

  it('does not ask to choose a stock again while its price is on the way, or when it does not come', async () => {
    let answer = () => {};
    const waiting = new Promise<void>((resolve) => (answer = resolve));
    fakeServer({
      ...reads,
      'GET /api/stocks/AAPL': async () => {
        await waiting;
        return { status: 503, body: { title: 'No Price Today', status: 503 } };
      },
    });
    openAt('?do=buy');
    expect(await screen.findByText('Choose a stock')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'AAPL' }));
    expect(screen.queryByText('Choose a stock')).not.toBeInTheDocument();
    answer();
    expect(await screen.findByText('No Price Today')).toBeInTheDocument();
    expect(screen.queryByText('Choose a stock')).not.toBeInTheDocument();
  });

  it('knows how many shares the cash pays for, to the last cent', async () => {
    fakeServer({
      ...reads,
      'GET /api/portfolios/p1': { body: { ...portfolio, balance: 6.85 } },
      'GET /api/stocks/F': { body: { symbol: 'F', price: 1.37, time: '2026-01-02T09:00:00Z', currency: 'USD' } },
    });
    openAt('?do=buy&ticker=F');
    expect(await screen.findByText('Your cash pays for up to 5 shares.')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Max' }));
    expect(screen.getByLabelText('Shares')).toHaveValue('5');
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

  it('is seen in the overview also when the shares were sold for what they had cost', async () => {
    fakeServer({
      ...reads,
      'GET /api/portfolios/p1': { body: { ...portfolio, balance: 1400 } },
      'GET /api/portfolios/p1/holdings': { body: [{ ...holding, remaining: 6, unrealizedGain: 120 }] },
      'GET /api/portfolios/p1/transactions': {
        body: [...reads['GET /api/portfolios/p1/transactions'].body, sale('2026-01-02T09:01:00', 'AAPL', 4, 100, 0)],
      },
    });
    openAt('');
    const card = await screen.findByRole('region', { name: 'Realized gain per stock' });
    expect(card).toHaveTextContent('AAPL$0.00');
    expect(card).not.toHaveTextContent('No sales yet');
  });
});

describe('depositing', () => {
  it('counts at once, also while there are no prices', async () => {
    let deposited = false;
    const movements = reads['GET /api/portfolios/p1/transactions'].body;
    fakeServer({
      ...reads,
      'POST /api/portfolios/p1/deposits': () => {
        deposited = true;
        return {};
      },
      'GET /api/portfolios/p1': () => ({ body: { ...portfolio, balance: deposited ? 1500 : 1000 } }),
      'GET /api/portfolios/p1/transactions': () => ({
        body: deposited ? [...movements, deposit('2026-01-03T09:00:00', 500)] : movements,
      }),
      'GET /api/portfolios/p1/holdings': () =>
        deposited ? { status: 503, body: { title: 'External API Error', status: 503 } } : { body: [holding] },
    });
    openAt('?do=deposit');
    await userEvent.type(await screen.findByLabelText('Amount'), '500');
    await userEvent.click(screen.getByRole('button', { name: 'Deposit $500.00' }));
    expect(await screen.findByText(/^Prices could not be updated/)).toBeInTheDocument();
    await waitFor(() =>
      expect(screen.getByRole('region', { name: 'Value and allocation' })).toHaveTextContent('Total value$2,700.00'),
    );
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
