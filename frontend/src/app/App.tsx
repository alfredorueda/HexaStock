import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { type ReactNode, lazy, useState } from 'react';
import { BrowserRouter, Route, Routes } from 'react-router';
import { ApiError } from '@/api/problem';
import { SignedInOnly } from '@/auth/SignedInOnly';
import { ActivityPage } from '@/portfolio/pages/ActivityPage';
import { HoldingsPage } from '@/portfolio/pages/HoldingsPage';
import { OverviewPage } from '@/portfolio/pages/OverviewPage';
import { PortfolioLayout } from '@/portfolio/pages/PortfolioLayout';
import { PortfoliosPage } from '@/portfolio/pages/PortfoliosPage';
import { ToastProvider } from '@/shared/ui/toast';
import { Frame } from './Frame';
import { NotFound } from './NotFound';

// The chart library is only needed here, so it is downloaded only when this page is opened.
const StatisticsPage = lazy(() => import('@/portfolio/pages/StatisticsPage'));

/** An answer such as 404 or 409, or 501 (not possible here), will not change by asking again; a lost connection may. */
const isFinal = (status: number) => (status >= 400 && status < 500) || status === 501;
const shouldRetry = (failures: number, error: Error) =>
  failures < 2 && !(error instanceof ApiError && isFinal(error.status));

const newClient = () =>
  new QueryClient({ defaultOptions: { queries: { retry: shouldRetry, retryDelay: 600, staleTime: 5_000 } } });

/** What the server has told one user. A new user gets a new, empty memory. */
function Memory({ children }: { children: ReactNode }) {
  const [client] = useState(newClient);
  return <QueryClientProvider client={client}>{children}</QueryClientProvider>;
}

export function App() {
  return (
    <ToastProvider>
      <BrowserRouter>
        <Memory>
          <SignedInOnly>
            {(userId) => (
              <Memory key={userId}>
                <Pages />
              </Memory>
            )}
          </SignedInOnly>
        </Memory>
      </BrowserRouter>
    </ToastProvider>
  );
}

function Pages() {
  return (
    <Routes>
      <Route element={<Frame />}>
        <Route index element={<PortfoliosPage />} />
        <Route path="portfolios/:id" element={<PortfolioLayout />}>
          <Route index element={<OverviewPage />} />
          <Route path="holdings" element={<HoldingsPage />} />
          <Route path="activity" element={<ActivityPage />} />
          <Route path="statistics" element={<StatisticsPage />} />
        </Route>
        <Route path="*" element={<NotFound />} />
      </Route>
    </Routes>
  );
}
