import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useState } from 'react';
import type { Valuation } from '@/portfolio/model/valuation';
import { fakeServer, renderApp } from '@/test/server';
import { ValueCard } from './ValueCard';

const HISTORY = 'GET /api/portfolios/p1/value-history';
const valuation = { total: 1200, netDeposits: 1000 } as Valuation;
const daysAgo = (days: number) => {
  const day = new Date();
  day.setDate(day.getDate() - days);
  return `${day.getFullYear()}-${String(day.getMonth() + 1).padStart(2, '0')}-${String(day.getDate()).padStart(2, '0')}`;
};
const show = () => renderApp(<ValueCard portfolioId="p1" valuation={valuation} />);

it('tells the gain of the chosen period, without the money put in', async () => {
  fakeServer({
    [HISTORY]: {
      body: [
        { date: daysAgo(200), value: 500, netDeposits: 500 },
        { date: daysAgo(60), value: 1150, netDeposits: 1000 },
      ],
    },
  });
  show();
  expect(await screen.findByText('+$200.00')).toBeInTheDocument();
  await userEvent.click(screen.getByRole('radio', { name: '30 days' }));
  expect(screen.getByText('+$50.00')).toBeInTheDocument();
  await userEvent.click(screen.getByRole('radio', { name: 'All time' }));
  await userEvent.click(screen.getByRole('button', { name: 'Show table' }));
  expect(screen.getAllByRole('row')).toHaveLength(4);
});

it('moves "today" when the page is left open past midnight', async () => {
  vi.useFakeTimers({ toFake: ['Date'], now: new Date(2026, 2, 10, 23, 50) });
  fakeServer({ [HISTORY]: { body: [{ date: '2026-03-09', value: 1000, netDeposits: 1000 }] } });
  function Page() {
    const [total, setTotal] = useState(1200);
    return (
      <>
        <button onClick={() => setTotal(1210)}>New price</button>
        <ValueCard portfolioId="p1" valuation={{ ...valuation, total }} />
      </>
    );
  }
  renderApp(<Page />);
  await userEvent.click(await screen.findByRole('button', { name: 'Show table' }));
  expect(screen.getByRole('row', { name: /^Mar 10, 2026/ })).toBeInTheDocument();
  vi.setSystemTime(new Date(2026, 2, 11, 0, 10));
  await userEvent.click(screen.getByRole('button', { name: 'New price' }));
  expect(screen.getByRole('row', { name: /^Mar 11, 2026/ })).toBeInTheDocument();
  vi.useRealTimers();
});

it('says when the line will start', async () => {
  fakeServer({ [HISTORY]: { body: [] } });
  show();
  expect(await screen.findByText('The line starts tomorrow')).toBeInTheDocument();
});

it('is not there when the provider has no past prices', async () => {
  fakeServer({ [HISTORY]: { status: 501, body: { title: 'Price History Unavailable', status: 501 } } });
  const { container } = show();
  await waitFor(() => expect(screen.queryByText('Value over time')).not.toBeInTheDocument());
  expect(container.querySelector('[role=alert]')).toBeNull();
});

it('offers another try when the prices do not arrive', async () => {
  let failing = true;
  fakeServer({
    [HISTORY]: () => (failing ? { status: 503, body: { title: 'External API Error', status: 503 } } : { body: [] }),
  });
  show();
  failing = await screen.findByText('External API Error').then(() => false);
  await userEvent.click(screen.getByRole('button', { name: 'Try again' }));
  expect(await screen.findByText('The line starts tomorrow')).toBeInTheDocument();
});
