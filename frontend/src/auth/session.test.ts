import { act, renderHook, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fakeServer } from '@/test/server';

const ada = { id: 'u1', email: 'ada@example.com', displayName: 'Ada Lovelace' };

const inMinutes = (minutes: number) => new Date(Date.now() + minutes * 60_000).toISOString();

const signedIn = (accessToken: string, minutes = 10) => ({
  body: { accessToken, accessTokenExpiresAt: inMinutes(minutes), sessionExpiresAt: inMinutes(60 * 24 * 7), user: ada },
});

const rejected = { status: 401, body: { title: 'Session Ended', detail: 'Sign in again', status: 401 } };

/** The module keeps the token in memory, so each test loads a new copy: a page just opened. */
const openPage = async () => {
  vi.resetModules();
  return { ...(await import('./session')), ...(await import('@/api/client')) };
};

const tokens = (calls: { path: string; token: string | null }[], path: string) =>
  calls.filter((call) => call.path === path).map((call) => call.token);

beforeEach(() => {
  localStorage.clear();
  sessionStorage.clear();
});

describe('a session in the browser', () => {
  it('sends the access token with every request', async () => {
    const calls = fakeServer({ 'POST /api/auth/sign-in': signedIn('first'), 'GET /api/portfolios': { body: [] } });
    const page = await openPage();
    await page.signIn('ada@example.com', 'a good password');
    await page.send(page.api.GET('/api/portfolios'));
    expect(tokens(calls, '/api/portfolios')).toEqual(['Bearer first']);
  });

  it('leaves nothing in the storage of the browser', async () => {
    fakeServer({ 'POST /api/auth/sign-in': signedIn('secret-token') });
    const page = await openPage();
    await page.signIn('ada@example.com', 'a good password');
    expect(localStorage).toHaveLength(0);
    expect(sessionStorage).toHaveLength(0);
    expect(document.cookie).toBe('');
  });

  it('renews a token that is about to end before using it', async () => {
    const calls = fakeServer({
      'POST /api/auth/sign-in': signedIn('almost over', 0.1),
      'POST /api/auth/refresh': signedIn('second'),
      'GET /api/portfolios': { body: [] },
    });
    const page = await openPage();
    await page.signIn('ada@example.com', 'a good password');
    await page.send(page.api.GET('/api/portfolios'));
    expect(tokens(calls, '/api/portfolios')).toEqual(['Bearer second']);
  });

  it('renews a rejected token once and repeats the request with its body', async () => {
    const calls = fakeServer({
      'POST /api/auth/sign-in': signedIn('first'),
      'POST /api/auth/refresh': signedIn('second'),
      'POST /api/portfolios': ({ token }) =>
        token === 'Bearer second' ? { status: 201, body: { id: 'p1' } } : rejected,
    });
    const page = await openPage();
    await page.signIn('ada@example.com', 'a good password');
    await page.send(page.api.POST('/api/portfolios', { body: { name: 'Savings' } }));
    const sent = calls.filter((call) => call.path === '/api/portfolios');
    expect(sent.map((call) => call.token)).toEqual(['Bearer first', 'Bearer second']);
    expect(sent[1]?.body).toEqual({ name: 'Savings' });
  });

  it('renews only once for several requests at the same time, because a refresh token works once', async () => {
    const calls = fakeServer({
      'POST /api/auth/sign-in': signedIn('first'),
      'POST /api/auth/refresh': signedIn('second'),
      'GET /api/portfolios': ({ token }) => (token === 'Bearer second' ? { body: [] } : rejected),
    });
    const page = await openPage();
    await page.signIn('ada@example.com', 'a good password');
    await Promise.all([1, 2, 3, 4].map(() => page.send(page.api.GET('/api/portfolios'))));
    expect(calls.filter((call) => call.path === '/api/auth/refresh')).toHaveLength(1);
  });

  it('does not repeat a request forever when the new token is rejected too', async () => {
    const calls = fakeServer({
      'POST /api/auth/sign-in': signedIn('first'),
      'POST /api/auth/refresh': signedIn('second'),
      'GET /api/portfolios': rejected,
    });
    const page = await openPage();
    await page.signIn('ada@example.com', 'a good password');
    await expect(page.send(page.api.GET('/api/portfolios'))).rejects.toMatchObject({ status: 401 });
    expect(calls.filter((call) => call.path === '/api/portfolios')).toHaveLength(2);
  });

  it('ends in every tab when the user signs out in one, without asking the server again', async () => {
    const calls = fakeServer({
      'POST /api/auth/sign-in': signedIn('first'),
      'POST /api/auth/refresh': signedIn('second'),
      'POST /api/auth/sign-out': { status: 204 },
    });
    const [one, other] = [await openPage(), await openPage()];
    await one.signIn('ada@example.com', 'a good password');
    const session = renderHook(() => other.useSession());
    await waitFor(() => expect(session.result.current).toMatchObject({ status: 'signed-in' }));

    await act(() => one.signOut());
    expect(session.result.current).toEqual({ status: 'signed-out', reason: 'left', email: undefined });
    expect(calls.map((call) => call.path)).toEqual(['/api/auth/sign-in', '/api/auth/refresh', '/api/auth/sign-out']);
  });

  it('stays closed when the answer to a renewal arrives after the user has signed out', async () => {
    let answer: (late: ReturnType<typeof signedIn>) => void = () => undefined;
    fakeServer({
      'POST /api/auth/sign-in': signedIn('almost over', 0.1),
      'POST /api/auth/refresh': () => new Promise((resolve) => (answer = resolve)),
      'POST /api/auth/sign-out': { status: 204 },
      'GET /api/portfolios': rejected,
    });
    const page = await openPage();
    await page.signIn('ada@example.com', 'a good password');
    const request = page.send(page.api.GET('/api/portfolios'));
    await page.signOut();
    answer(signedIn('too late'));
    await expect(request).rejects.toMatchObject({ status: 401 });
    expect(renderHook(() => page.useSession()).result.current).toMatchObject({ status: 'signed-out', reason: 'left' });
  });

  it('keeps the user signed in when signing out does not reach the server', async () => {
    fakeServer({ 'POST /api/auth/sign-in': signedIn('first'), 'GET /api/portfolios': { body: [] } });
    const page = await openPage();
    await page.signIn('ada@example.com', 'a good password');
    await expect(page.signOut()).rejects.toMatchObject({ status: 0 });
    await expect(page.send(page.api.GET('/api/portfolios'))).resolves.toEqual([]);
  });
});
