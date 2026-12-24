import createClient from 'openapi-fetch';
import { useSyncExternalStore } from 'react';
import { ApiError } from '@/api/problem';
import type { paths } from '@/api/schema';
import { send } from '@/api/send';
import type { SignedIn, User } from '@/api/types';

/**
 * Who is signed in, and the tokens behind it.
 *
 * The access token lives in this module and nowhere else: not in localStorage, not in a cookie
 * that a script can read. Closing or reloading the page forgets it. The refresh token is in an
 * HttpOnly cookie that this code never sees; the browser attaches it to /api/auth by itself.
 */
export type SessionState =
  | { status: 'checking' }
  | { status: 'unreachable' }
  | { status: 'signed-in'; user: User }
  | { status: 'signed-out'; reason: 'none' | 'left' | 'ended'; email?: string };

/** Ask for a new token a little before the old one ends, so that no request meets a dead one. */
const RENEW_BEFORE_MS = 20_000;
/** Browsers fire timers longer than this at once. */
const LONGEST_TIMER_MS = 2 ** 31 - 1;

let state: SessionState = { status: 'checking' };
let accessToken: { value: string; endsAt: number } | null = null;
let endTimer: ReturnType<typeof setTimeout> | undefined;
let renewal: Promise<void> | null = null;

const listeners = new Set<() => void>();
const network = (request: Request) => globalThis.fetch(request);
const auth = createClient<paths>({ baseUrl: globalThis.location.origin, fetch: network });

function change(next: SessionState) {
  state = next;
  for (const listener of listeners) listener();
}

const subscribe = (listener: () => void) => {
  listeners.add(listener);
  return () => listeners.delete(listener);
};

export const useSession = () => useSyncExternalStore(subscribe, () => state);

export function useUser(): User | null {
  const session = useSession();
  return session.status === 'signed-in' ? session.user : null;
}

/** Starts using a session that the server has just opened or continued. */
export function begin(answer: SignedIn) {
  accessToken = { value: answer.accessToken, endsAt: Date.parse(answer.accessTokenExpiresAt) };
  clearTimeout(endTimer);
  const left = Date.parse(answer.sessionExpiresAt) - Date.now();
  endTimer = setTimeout(() => stop('ended'), Math.min(Math.max(left, 0), LONGEST_TIMER_MS));
  if (state.status !== 'signed-in' || state.user.id !== answer.user.id) {
    change({ status: 'signed-in', user: answer.user });
  }
}

function stop(reason: 'none' | 'left' | 'ended') {
  const email = state.status === 'signed-in' ? state.user.email : undefined;
  accessToken = null;
  clearTimeout(endTimer);
  change({ status: 'signed-out', reason, email: reason === 'ended' ? email : undefined });
}

export async function signIn(email: string, password: string) {
  begin((await send(auth.POST('/api/auth/sign-in', { body: { email, password } }))) as SignedIn);
  otherTabs?.postMessage('changed');
}

export async function register(displayName: string, email: string, password: string) {
  await send(auth.POST('/api/auth/register', { body: { displayName, email, password } }));
  await signIn(email, password);
}

/** Closes the session on the server. If the server does not answer, the user is still signed in and is told so. */
export async function signOut() {
  await send(auth.POST('/api/auth/sign-out'));
  stop('left');
  otherTabs?.postMessage('left');
}

/** Looks for a session that this browser already has. Runs when the page opens. */
export async function resume() {
  change({ status: 'checking' });
  try {
    await renew();
  } catch {
    if (state.status === 'checking') change({ status: 'unreachable' });
  }
}

/**
 * Asks for a new access token.
 *
 * A refresh token works once, so two renewals must never overlap. Inside this tab they share one
 * promise; between tabs the browser's lock makes them wait, and each one sends the current cookie.
 */
function renew() {
  renewal ??= oneTabAtATime(async () => {
    const wasSignedIn = state.status === 'signed-in';
    // The user may sign out, here or in another tab, while the answer is on its way. Then the answer is too late.
    const tooLate = () => wasSignedIn && state.status !== 'signed-in';
    try {
      const answer = (await send(auth.POST('/api/auth/refresh'))) as SignedIn;
      if (!tooLate()) begin(answer);
    } catch (error) {
      if (!(error instanceof ApiError && error.status === 401)) throw error;
      if (!tooLate()) stop(wasSignedIn ? 'ended' : 'none');
    }
  }).finally(() => {
    renewal = null;
  });
  return renewal;
}

async function oneTabAtATime(task: () => Promise<void>): Promise<void> {
  // Only secure pages have locks. Without them, the server's retry window covers a close call.
  if (navigator.locks) await navigator.locks.request('hexastock-session', task);
  else await task();
}

/** `fetch` with the access token. Renews the token when it is about to end or the server rejects it. */
export async function fetchWithToken(request: Request): Promise<Response> {
  if (accessToken && accessToken.endsAt - Date.now() < RENEW_BEFORE_MS) await renew();
  const sent = accessToken?.value;
  const again = request.clone();
  const response = await network(withToken(request));
  if (response.status !== 401 || !sent) return response;
  // Another request may have renewed the token while this one was traveling.
  if (accessToken?.value === sent) await renew();
  return accessToken ? network(withToken(again)) : response;
}

function withToken(request: Request) {
  if (accessToken) request.headers.set('Authorization', `Bearer ${accessToken.value}`);
  return request;
}

// Signing in or out in one tab must reach the others: they share the cookie, so they share the user.
const otherTabs = typeof BroadcastChannel === 'undefined' ? null : new BroadcastChannel('hexastock-session');
otherTabs?.addEventListener('message', ({ data }) => {
  if (data !== 'left') void renew().catch(() => undefined);
  else if (state.status === 'signed-in') stop('left');
});
