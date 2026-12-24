import { randomUUID } from 'node:crypto';
import AxeBuilder from '@axe-core/playwright';
import { type Page, expect } from '@playwright/test';

export type Person = { name: string; email: string; password: string };

/** Somebody new for each test, so that tests can run at the same time and be repeated. */
export const somebody = (name = 'Ada Lovelace'): Person => ({
  name,
  email: `e2e-${randomUUID()}@example.com`,
  password: randomUUID(),
});

export async function register(page: Page, person: Person) {
  await page.goto('/register');
  await page.getByLabel('Your name').fill(person.name);
  await page.getByLabel('E-mail').fill(person.email);
  await page.getByLabel('Password', { exact: true }).fill(person.password);
  await page.getByRole('button', { name: 'Create account' }).click();
  await expect(page.getByRole('heading', { name: 'Portfolios' })).toBeVisible();
}

export async function signIn(page: Page, person: Person) {
  await page.getByLabel('E-mail').fill(person.email);
  await page.getByLabel('Password', { exact: true }).fill(person.password);
  await page.getByRole('button', { name: 'Sign in' }).click();
}

/** The button is in the side bar on wide screens and behind the account button on the rest. */
export async function signOut(page: Page) {
  const account = page.getByRole('button', { name: /^Account of/ });
  if (await account.isVisible()) await account.click();
  await page.getByRole('button', { name: 'Sign out' }).filter({ visible: true }).click();
  await expect(page.getByText('You have signed out.')).toBeVisible();
}

export async function createPortfolio(page: Page, name: string) {
  await page.getByRole('link', { name: 'New portfolio' }).click();
  await page.getByLabel('Portfolio name').fill(name);
  await page.getByRole('button', { name: 'Create portfolio' }).click();
  await expect(page.getByRole('heading', { level: 1, name })).toBeVisible();
}

export async function deposit(page: Page, amount: string) {
  await page.getByRole('link', { name: 'Move cash' }).first().click();
  await page.getByLabel('Amount').fill(amount);
  await page.getByRole('button', { name: /^Deposit \$/ }).click();
  await expect(page.getByRole('dialog')).toBeHidden();
}

/** The value at the end of each of the last days, as the API gives it: a steady gain on ten thousand dollars. */
export const aPast = (days: number) =>
  Array.from({ length: days }, (_, i) => {
    const day = new Date();
    day.setDate(day.getDate() - (days - i));
    // The Swedish format is the ISO one, but in local time.
    return { date: day.toLocaleDateString('sv'), value: 9_900 + i * 1.5, netDeposits: 10_000 };
  });

/** No accessibility problem that axe can find (WCAG 2.2 A and AA), and nothing wider than the screen. */
export async function expectSoundPage(page: Page, where: string) {
  // A half-faded panel has half its contrast, so wait until everything has stopped moving.
  await page.evaluate(() =>
    Promise.all(document.getAnimations().map((animation) => animation.finished.catch(() => undefined))),
  );
  const { violations } = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'])
    .analyze();
  const found = violations.map(({ id, nodes }) => `${id}: ${nodes.map((node) => node.target.join(' ')).join(', ')}`);
  expect.soft(found, `accessibility of ${where}`).toEqual([]);
  // An open panel scrolls on its own, so the page alone does not show what is cut off inside it.
  const extra = await page.evaluate(() =>
    Math.max(
      ...[document.documentElement, ...document.querySelectorAll('dialog[open], dialog[open] > *')].map(
        (box) => box.scrollWidth - box.clientWidth,
      ),
    ),
  );
  expect.soft(extra, `pixels outside the screen in ${where}`).toBe(0);
}

/** Collects what the browser complains about. A visitor without a session gets a 401: that one is expected. */
export function complaints(page: Page) {
  const found: string[] = [];
  page.on('pageerror', (error) => found.push(error.message));
  page.on('console', (message) => {
    const expected = message.location().url.endsWith('/api/auth/refresh') && message.text().includes('401');
    if (['error', 'warning'].includes(message.type()) && !expected) found.push(message.text());
  });
  return found;
}
