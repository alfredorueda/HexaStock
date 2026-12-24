import { expect, test } from '@playwright/test';
import {
  aPast,
  complaints,
  createPortfolio,
  deposit,
  expectSoundPage,
  register,
  signIn,
  signOut,
  somebody,
} from './support';

// The whole visit of a new user, once for each size and theme.
test('register, buy, sell, sign out and come back', async ({ page }) => {
  const problems = complaints(page);
  const ada = somebody();

  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'Sign in' })).toBeVisible();
  await expectSoundPage(page, 'sign in');
  await page.getByRole('link', { name: 'Create an account' }).click();
  await expect(page.getByRole('heading', { name: 'Create your account' })).toBeVisible();
  await page.getByRole('button', { name: 'Create account' }).click();
  await expectSoundPage(page, 'register, with mistakes');
  await register(page, ada);
  await expectSoundPage(page, 'no portfolios yet');

  await createPortfolio(page, 'Savings');
  await deposit(page, '10000');
  await expect(page.getByText(/^Good (morning|afternoon|evening), Ada$/)).toBeVisible();
  await expect(page.getByText('$10,000.00').first()).toBeVisible();

  await page.getByRole('link', { name: 'Buy', exact: true }).click();
  const sheet = page.getByRole('dialog');
  await sheet.getByLabel('Stock', { exact: true }).fill('AAPL');
  await sheet.getByLabel('Shares', { exact: true }).fill('10');
  await expect(sheet.getByText('You pay about')).toBeVisible();
  await expectSoundPage(page, 'buy');
  await sheet.getByRole('button', { name: 'Buy 10 shares of AAPL' }).click();
  await expect(sheet).toBeHidden();

  await page.getByRole('link', { name: 'Sell', exact: true }).click();
  await sheet.getByRole('button', { name: 'AAPL' }).click();
  await sheet.getByLabel('Shares', { exact: true }).fill('4');
  await sheet.getByRole('button', { name: 'Sell 4 shares of AAPL' }).click();
  await expect(sheet.getByText('You sold 4 shares of AAPL')).toBeVisible();
  await expectSoundPage(page, 'receipt of a sale');
  await sheet.getByRole('button', { name: 'Done' }).click();
  await expect(page.getByText('No line yet')).toBeVisible();
  await expectSoundPage(page, 'overview');

  // A new portfolio has no past, so the test lends it one.
  await page.route('**/value-history', (route) => route.fulfill({ json: aPast(200) }));
  await page.reload();
  const chart = page.getByRole('region', { name: 'Value over time' });
  await expect(chart.getByText('Today')).toBeVisible();
  await chart.getByText('30 days', { exact: true }).click();
  await chart.locator('.recharts-surface').hover();
  await expect(chart.getByText('Today')).toBeHidden();
  await expectSoundPage(page, 'overview with a past');
  await chart.getByRole('button', { name: 'Show table' }).click();
  await expect(chart.getByRole('row')).toHaveCount(31);
  await expectSoundPage(page, 'overview with the table of the value');

  await page.getByRole('link', { name: 'All portfolios' }).first().click();
  const everything = page.getByRole('region', { name: 'Everything together' });
  await expect(everything.getByText('All your portfolios')).toBeVisible();
  await expect(page.getByRole('region', { name: 'Your stocks' }).getByText('AAPL')).toBeVisible();
  await expectSoundPage(page, 'portfolios');
  await everything.getByRole('slider').hover();
  await expect(everything.getByText('All your portfolios')).toBeHidden();
  await page
    .getByRole('link', { name: /^Savings/ })
    .last()
    .click();

  const tabs = page.getByRole('navigation', { name: 'Pages of Savings' });
  await tabs.getByRole('link', { name: 'Holdings' }).click();
  await expect(page).toHaveURL(/\/holdings$/);
  await expect(page.getByText('Apple').first()).toBeVisible();
  await expectSoundPage(page, 'holdings');
  await tabs.getByRole('link', { name: 'Activity' }).click();
  await expect(page).toHaveURL(/\/activity$/);
  await expect(page.getByRole('heading', { name: '3 movements' })).toBeVisible();
  await expect(page.getByRole('row', { name: /Sale AAPL/ })).toBeVisible();
  await expectSoundPage(page, 'activity');
  await tabs.getByRole('link', { name: 'Statistics' }).click();
  await expect(page.getByRole('heading', { name: 'Invested capital' })).toBeVisible();
  await expectSoundPage(page, 'statistics');

  await signOut(page);
  await expect(page).toHaveURL('/');
  await expect(page.getByText('Savings')).toHaveCount(0);
  await signIn(page, ada);
  await expect(page.getByRole('heading', { name: 'Savings' })).toBeVisible();
  // The map arrives after the portfolios, with an animation of its own.
  await expect(page.getByRole('region', { name: 'Your stocks' })).toBeVisible();
  await expectSoundPage(page, 'portfolios');

  expect(problems).toEqual([]);
});
