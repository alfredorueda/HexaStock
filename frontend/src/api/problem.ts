import type { Problem } from './types';

/** An answer of the API that is not a success, or no answer at all (status 0). */
export class ApiError extends Error {
  readonly problem: Problem;

  constructor(problem: Problem) {
    super(problem.detail || problem.title);
    this.name = 'ApiError';
    this.problem = problem;
  }

  get status() {
    return this.problem.status;
  }
}

const UNREACHABLE: Problem = {
  status: 0,
  title: 'HexaStock is not answering',
  detail: 'Check that the application is running, then try again.',
};

const FALLBACK_TITLES: Record<number, string> = {
  400: 'That request was not accepted',
  401: 'You need to sign in',
  403: 'You cannot do that',
  404: 'Nothing was found here',
  503: 'Prices are not available right now',
};

/** Turns whatever came back into a Problem. The body may be Problem Details, other JSON or nothing. */
export function toProblem(status: number, body: unknown): Problem {
  const { title, detail } = (typeof body === 'object' && body !== null ? body : {}) as Partial<Problem>;
  return {
    status,
    title: title || FALLBACK_TITLES[status] || 'Something went wrong',
    detail: detail || (status >= 500 ? 'The server could not complete the request. Try again in a moment.' : ''),
  };
}

export function problemOf(error: unknown): Problem {
  if (error instanceof ApiError) return error.problem;
  return UNREACHABLE;
}

/** The proxy answers 502 or 504 when the application behind it is down. */
export function isUnreachable(status: number) {
  return status === 502 || status === 504;
}

export const unreachable = () => new ApiError(UNREACHABLE);
