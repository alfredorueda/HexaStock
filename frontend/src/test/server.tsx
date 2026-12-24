import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render } from '@testing-library/react';
import type { ReactNode } from 'react';
import { MemoryRouter } from 'react-router';
import { vi } from 'vitest';
import { ToastProvider } from '@/shared/ui/toast';

export type Call = { method: string; path: string; body: unknown; token: string | null };
type Answer = { status?: number; body?: unknown };

/** Replaces the network. Each route answers a fixed value; the calls made are recorded. */
export function fakeServer(routes: Record<string, Answer | ((call: Call) => Answer | Promise<Answer>)>) {
  const calls: Call[] = [];
  vi.stubGlobal('fetch', async (input: Request) => {
    const text = await input.text();
    const call = {
      method: input.method,
      path: new URL(input.url).pathname,
      body: text ? JSON.parse(text) : undefined,
      token: input.headers.get('Authorization'),
    };
    calls.push(call);
    const route = routes[`${call.method} ${call.path}`];
    if (!route) throw new TypeError(`No route for ${call.method} ${call.path}`);
    const { status = 200, body } = typeof route === 'function' ? await route(call) : route;
    return new Response(body === undefined ? null : JSON.stringify(body), {
      status,
      headers: { 'Content-Type': status < 400 ? 'application/json' : 'application/problem+json' },
    });
  });
  return calls;
}

export function renderApp(ui: ReactNode, at = '/') {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <ToastProvider>
        <MemoryRouter initialEntries={[at]}>{ui}</MemoryRouter>
      </ToastProvider>
    </QueryClientProvider>,
  );
}
