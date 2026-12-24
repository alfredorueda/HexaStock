import { act, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fakeServer } from '@/test/server';

const ada = { id: 'u1', email: 'ada@example.com', displayName: 'Ada Lovelace' };
const grace = { id: 'u2', email: 'grace@example.com', displayName: 'Grace Hopper' };
const later = (ms: number) => new Date(Date.now() + ms).toISOString();
const session = (user: typeof ada, sessionMs = 3_600_000) => ({
  body: {
    accessToken: `token of ${user.id}`,
    accessTokenExpiresAt: later(600_000),
    sessionExpiresAt: later(sessionMs),
    user,
  },
});
const noSession = { status: 401, body: { title: 'Session Ended', detail: 'Sign in again.', status: 401 } };
const portfolio = (id: string, name: string) => ({ id, name, balance: 100, createdAt: '2026-01-01T09:00:00' });

/** Opens the whole application at an address, as the browser does. */
async function open(at: string) {
  vi.resetModules();
  window.history.replaceState(null, '', at);
  const { App } = await import('@/app/App');
  const { render } = await import('@testing-library/react');
  render(<App />);
  return userEvent.setup();
}

beforeEach(() => window.history.replaceState(null, '', '/'));

describe('signing in', () => {
  it('asks a visitor to sign in and then shows their portfolios', async () => {
    const calls = fakeServer({
      'POST /api/auth/refresh': noSession,
      'POST /api/auth/sign-in': session(ada),
      'GET /api/portfolios': { body: [portfolio('p1', 'Savings')] },
      'GET /api/portfolios/p1/holdings': { body: [] },
    });
    const user = await open('/');
    await user.type(await screen.findByLabelText('E-mail'), ' ada@example.com ');
    await user.type(screen.getByLabelText('Password'), 'a good password{Enter}');
    expect(await screen.findByRole('heading', { name: 'Savings' })).toBeVisible();
    expect(calls.find((call) => call.path === '/api/auth/sign-in')?.body).toEqual({
      email: 'ada@example.com',
      password: 'a good password',
    });
  });

  it('never asks for portfolios before somebody signs in', async () => {
    const calls = fakeServer({ 'POST /api/auth/refresh': noSession });
    await open('/portfolios/p1');
    await screen.findByRole('heading', { name: 'Sign in' });
    expect(calls.map((call) => call.path)).toEqual(['/api/auth/refresh']);
  });

  it('continues the session of a page that was reloaded', async () => {
    fakeServer({ 'POST /api/auth/refresh': session(ada), 'GET /api/portfolios': { body: [] } });
    await open('/');
    expect((await screen.findAllByText('Ada Lovelace')).length).toBeGreaterThan(0);
  });

  it('shows the words of the server when the password is wrong', async () => {
    fakeServer({
      'POST /api/auth/refresh': noSession,
      'POST /api/auth/sign-in': {
        status: 401,
        body: { title: 'Invalid Credentials', detail: 'The e-mail or the password is not correct', status: 401 },
      },
    });
    const user = await open('/');
    await user.type(await screen.findByLabelText('E-mail'), 'ada@example.com');
    await user.type(screen.getByLabelText('Password'), 'wrong{Enter}');
    expect(await screen.findByRole('alert')).toHaveTextContent('The e-mail or the password is not correct');
  });

  it('says so when the server does not answer, and tries again', async () => {
    const routes: Parameters<typeof fakeServer>[0] = {};
    fakeServer(routes);
    const user = await open('/');
    expect(await screen.findByText('HexaStock is not answering')).toBeVisible();
    routes['POST /api/auth/refresh'] = noSession;
    await user.click(screen.getByRole('button', { name: 'Try again' }));
    expect(await screen.findByRole('heading', { name: 'Sign in' })).toBeVisible();
  });
});

describe('registering', () => {
  it('creates the account and signs in', async () => {
    const calls = fakeServer({
      'POST /api/auth/refresh': noSession,
      'POST /api/auth/register': { status: 201, body: ada },
      'POST /api/auth/sign-in': session(ada),
      'GET /api/portfolios': { body: [] },
    });
    const user = await open('/register');
    await user.type(await screen.findByLabelText('Your name'), 'Ada Lovelace');
    await user.type(screen.getByLabelText('E-mail'), 'ada@example.com');
    await user.type(screen.getByLabelText('Password'), 'a good password');
    await user.click(screen.getByRole('button', { name: 'Create account' }));
    expect((await screen.findAllByText('Ada Lovelace')).length).toBeGreaterThan(0);
    expect(calls.find((call) => call.path === '/api/auth/register')?.body).toEqual({
      displayName: 'Ada Lovelace',
      email: 'ada@example.com',
      password: 'a good password',
    });
    expect(window.location.pathname).toBe('/');
  });

  it('explains each mistake next to its field and sends nothing', async () => {
    const calls = fakeServer({ 'POST /api/auth/refresh': noSession });
    const user = await open('/register');
    await user.type(await screen.findByLabelText('E-mail'), 'ada');
    await user.type(screen.getByLabelText('Password'), 'short');
    await user.click(screen.getByRole('button', { name: 'Create account' }));
    expect(screen.getByLabelText('Your name')).toBeInvalid();
    expect(screen.getByLabelText('E-mail')).toBeInvalid();
    expect(screen.getByLabelText('Password')).toHaveAccessibleDescription('Use at least 10 characters.');
    expect(calls).toHaveLength(1);
  });
});

describe('the end of a session', () => {
  it('asks to sign in again on the same page when the server ends it', async () => {
    let ended = false;
    fakeServer({
      'POST /api/auth/refresh': () => (ended ? noSession : session(ada)),
      'POST /api/auth/sign-in': () => {
        ended = false;
        return session(ada);
      },
      'GET /api/portfolios': () => (ended ? noSession : { body: [portfolio('p1', 'Savings')] }),
      'GET /api/portfolios/p1': () => (ended ? noSession : { body: portfolio('p1', 'Savings') }),
      'GET /api/portfolios/p1/holdings': () => (ended ? noSession : { body: [] }),
      'GET /api/portfolios/p1/transactions': () => (ended ? noSession : { body: [] }),
      'POST /api/portfolios/p1/deposits': () => (ended ? noSession : { status: 200 }),
    });
    const user = await open('/portfolios/p1?do=deposit');
    await user.type(await screen.findByLabelText('Amount'), '50');
    ended = true;
    await user.click(screen.getByRole('button', { name: /^Deposit \$50/ }));
    expect(await screen.findByText('Your session has ended.')).toBeVisible();
    expect(screen.getByLabelText('E-mail')).toHaveValue('ada@example.com');
    await user.type(screen.getByLabelText('Password'), 'a good password{Enter}');
    expect(await screen.findByRole('heading', { level: 1, name: 'Savings' })).toBeInTheDocument();
    expect(window.location.pathname).toBe('/portfolios/p1');
  });

  it('notices by itself that the seven days are over', async () => {
    fakeServer({ 'POST /api/auth/refresh': session(ada, 150), 'GET /api/portfolios': { body: [] } });
    await open('/');
    await screen.findAllByText('Ada Lovelace');
    expect(await screen.findByText('Your session has ended.')).toBeVisible();
  });

  it('leaves the page of the user who signed out in another tab', async () => {
    fakeServer({
      'POST /api/auth/refresh': session(ada),
      'GET /api/portfolios': { body: [portfolio('p1', 'Savings')] },
      'GET /api/portfolios/p1': { body: portfolio('p1', 'Savings') },
      'GET /api/portfolios/p1/holdings': { body: [] },
      'GET /api/portfolios/p1/transactions': { body: [] },
    });
    await open('/portfolios/p1');
    await screen.findByRole('heading', { level: 1, name: 'Savings' });
    act(() => new BroadcastChannel('hexastock-session').postMessage('left'));
    expect(await screen.findByText('You have signed out.')).toBeVisible();
    expect(screen.getByLabelText('E-mail')).toHaveValue('');
    expect(window.location.pathname).toBe('/');
    await userEvent.click(screen.getByRole('link', { name: 'Create an account' }));
    expect(screen.getByRole('heading', { name: 'Create your account' })).toBeVisible();
  });

  it('shows the next user nothing of the one before', async () => {
    let current = ada;
    let mine = [portfolio('p1', 'Savings of Ada')];
    fakeServer({
      'POST /api/auth/refresh': () => session(current),
      'POST /api/auth/sign-out': { status: 204 },
      'POST /api/auth/sign-in': () => session(current),
      'GET /api/portfolios': () => ({ body: mine }),
      'GET /api/portfolios/p1/holdings': { body: [] },
    });
    const user = await open('/portfolios?from=ada');
    await screen.findAllByText('Savings of Ada');
    const [signOut] = screen.getAllByRole('button', { name: 'Sign out' });
    if (!signOut) throw new Error('No button to sign out');
    await user.click(signOut);
    expect(await screen.findByText('You have signed out.')).toBeVisible();
    expect(screen.queryByText('Savings of Ada')).not.toBeInTheDocument();
    expect(window.location.pathname + window.location.search).toBe('/');

    current = grace;
    mine = [];
    await user.type(screen.getByLabelText('E-mail'), 'grace@example.com');
    await user.type(screen.getByLabelText('Password'), 'another password{Enter}');
    expect((await screen.findAllByText('Grace Hopper')).length).toBeGreaterThan(0);
    await waitFor(() => expect(screen.queryByText('Savings of Ada')).not.toBeInTheDocument());
  });
});
