// The demonstration user. Its password is public, so use it only with disposable local data.
export const DEMO = { email: 'demo@example.com', displayName: 'Demo Investor', password: 'demo-investor-1' };

export const BASE = process.env.HEXASTOCK_API ?? 'http://localhost:8081';

async function request(method, path, body, token) {
  const response = await fetch(BASE + path, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token && { Authorization: `Bearer ${token}` }) },
    body: body && JSON.stringify(body),
  });
  return { status: response.status, text: await response.text() };
}

function read({ status, text }, what) {
  if (status >= 400) throw new Error(`${what} answered ${status}: ${text}`);
  return text ? JSON.parse(text) : null;
}

/** Creates the user if it does not exist, signs in and returns a function that calls the API as that user. */
export async function asDemoUser() {
  const created = await request('POST', '/api/auth/register', DEMO);
  if (created.status !== 409) read(created, 'Registering the demonstration user');
  const { accessToken } = read(await request('POST', '/api/auth/sign-in', DEMO), 'Signing in');
  return async (method, path, body) => read(await request(method, path, body, accessToken), `${method} ${path}`);
}
