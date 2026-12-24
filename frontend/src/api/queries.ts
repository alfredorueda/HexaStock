import { focusManager, useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect } from 'react';
import { api, send } from './client';
import type {
  ClosingPrice,
  ClosingValue,
  CreatedPortfolio,
  Holding,
  Portfolio,
  Quote,
  SaleReceipt,
  Transaction,
} from './types';

/** How often prices are asked for again while a page that shows them is open. */
export const PRICE_REFRESH_MS = 15_000;

const keys = {
  portfolios: ['portfolios'] as const,
  anyPortfolio: ['portfolio'] as const,
  portfolio: (id: string) => ['portfolio', id] as const,
  details: (id: string) => ['portfolio', id, 'details'] as const,
  holdings: (id: string) => ['portfolio', id, 'holdings'] as const,
  transactions: (id: string) => ['portfolio', id, 'transactions'] as const,
  valueHistory: (id: string) => ['value-history', id] as const,
  closingPrices: (symbol: string, from: string, to: string) => ['closing-prices', symbol, from, to] as const,
  quote: (symbol: string) => ['quote', symbol] as const,
};

const path = (id: string) => ({ params: { path: { id } } });

/**
 * Asks again for the portfolios on the screen: prices change, and another tab or program may have sent an order.
 * Everything at once, because new shares with the old cash would give a wrong total.
 */
export function useAutoRefresh() {
  const client = useQueryClient();
  useEffect(() => {
    const timer = setInterval(() => {
      if (!focusManager.isFocused()) return;
      for (const queryKey of [keys.portfolios, keys.anyPortfolio])
        void client.invalidateQueries({ queryKey }, { cancelRefetch: false });
    }, PRICE_REFRESH_MS);
    return () => clearInterval(timer);
  }, [client]);
}

const holdingsQuery = (id: string) => ({
  queryKey: keys.holdings(id),
  queryFn: () => send(api.GET('/api/portfolios/{id}/holdings', path(id))) as Promise<Holding[]>,
});

/** The API does not promise an order. Oldest first, a new one goes to the end and the others stay in their place. */
const oldestFirst = (portfolios: Portfolio[]) =>
  [...portfolios].sort((a, b) => a.createdAt.localeCompare(b.createdAt) || a.name.localeCompare(b.name));

export const usePortfolios = () =>
  useQuery({
    queryKey: keys.portfolios,
    queryFn: () => send(api.GET('/api/portfolios')) as Promise<Portfolio[]>,
    select: oldestFirst,
  });

export const usePortfolio = (id: string) =>
  useQuery({
    queryKey: keys.details(id),
    queryFn: () => send(api.GET('/api/portfolios/{id}', path(id))) as Promise<Portfolio>,
  });

export const useHoldings = (id: string) => useQuery(holdingsQuery(id));

export const useHoldingsOfAll = (ids: string[]) => useQueries({ queries: ids.map(holdingsQuery) });

const transactionsQuery = (id: string) => ({
  queryKey: keys.transactions(id),
  queryFn: () => send(api.GET('/api/portfolios/{id}/transactions', path(id))) as Promise<Transaction[]>,
});

export const useTransactions = (id: string) => useQuery(transactionsQuery(id));

export const useTransactionsOfAll = (ids: string[]) => useQueries({ queries: ids.map(transactionsQuery) });

/**
 * The value at the end of each past day. An order cannot change it, so its key is apart from the
 * rest of the portfolio and nothing asks for it again after buying or selling.
 */
const valueHistoryQuery = (id: string) => ({
  queryKey: keys.valueHistory(id),
  queryFn: () => send(api.GET('/api/portfolios/{id}/value-history', path(id))) as Promise<ClosingValue[]>,
  staleTime: 60 * 60_000,
});

export const useValueHistory = (id: string) => useQuery(valueHistoryQuery(id));

export const useValueHistoryOfAll = (ids: string[]) => useQueries({ queries: ids.map(valueHistoryQuery) });

/** How each stock closed on the days of a period, both included. They never change. */
export const useClosingPricesOfAll = (symbols: string[], from: string, to: string) =>
  useQueries({
    queries: symbols.map((symbol) => ({
      queryKey: keys.closingPrices(symbol, from, to),
      queryFn: () =>
        send(
          api.GET('/api/stocks/{symbol}/closing-prices', { params: { path: { symbol }, query: { from, to } } }),
        ) as Promise<ClosingPrice[]>,
      staleTime: Infinity,
    })),
  });

export const useQuote = (symbol: string) =>
  useQuery({
    queryKey: keys.quote(symbol),
    queryFn: () => send(api.GET('/api/stocks/{symbol}', { params: { path: { symbol } } })) as Promise<Quote>,
    enabled: /^[A-Z]{1,5}$/.test(symbol),
    refetchInterval: PRICE_REFRESH_MS,
    retry: false,
  });

export function useCreatePortfolio() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (name: string) => send(api.POST('/api/portfolios', { body: { name } })) as Promise<CreatedPortfolio>,
    onSuccess: () => client.invalidateQueries({ queryKey: keys.portfolios }),
  });
}

/** Buying, selling, depositing and withdrawing change the balance, the holdings and the history together. */
function useChange<Input, Output>(id: string, change: (input: Input) => Promise<Output>) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: change,
    onSuccess: () =>
      Promise.all([
        client.invalidateQueries({ queryKey: keys.portfolio(id) }),
        client.invalidateQueries({ queryKey: keys.portfolios }),
      ]),
  });
}

export type Order = { ticker: string; quantity: number };

export const useBuy = (id: string) =>
  useChange(id, (body: Order) => send(api.POST('/api/portfolios/{id}/purchases', { ...path(id), body })));

export const useSell = (id: string) =>
  useChange(
    id,
    (body: Order) => send(api.POST('/api/portfolios/{id}/sales', { ...path(id), body })) as Promise<SaleReceipt>,
  );

export const useDeposit = (id: string) =>
  useChange(id, (amount: number) => send(api.POST('/api/portfolios/{id}/deposits', { ...path(id), body: { amount } })));

export const useWithdraw = (id: string) =>
  useChange(id, (amount: number) =>
    send(api.POST('/api/portfolios/{id}/withdrawals', { ...path(id), body: { amount } })),
  );
