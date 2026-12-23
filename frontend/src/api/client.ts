import createClient from 'openapi-fetch';
import { ApiError, isUnreachable, toProblem, unreachable } from './problem';
import type { paths } from './schema';

export const api = createClient<paths>({
  baseUrl: globalThis.location.origin,
  // Looked up on every call, not once at start-up, so that tests can replace the network.
  fetch: (request) => globalThis.fetch(request),
});

type Result<T> = { data?: T; error?: unknown; response: Response };

/** Waits for a request and returns its data, or throws an ApiError that carries the Problem Details. */
export async function send<T>(request: Promise<Result<T>>): Promise<T> {
  let result: Result<T>;
  try {
    result = await request;
  } catch {
    throw unreachable();
  }
  if (!result.response.ok) {
    if (isUnreachable(result.response.status)) throw unreachable();
    throw new ApiError(toProblem(result.response.status, result.error));
  }
  return result.data as T;
}
