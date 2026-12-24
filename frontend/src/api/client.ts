import createClient from 'openapi-fetch';
import { fetchWithToken } from '@/auth/session';
import type { paths } from './schema';

/** The API as the signed-in user sees it: every request carries the access token. */
export const api = createClient<paths>({ baseUrl: globalThis.location.origin, fetch: fetchWithToken });

export { send } from './send';
