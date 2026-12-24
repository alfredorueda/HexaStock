import { expect, test } from '@playwright/test';
import { createPortfolio, deposit, register, signIn, somebody } from './support';

test('the page can be reloaded, and no script can read a token', async ({ page, context }) => {
  await register(page, somebody());
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Portfolios' })).toBeVisible();

  const [cookie, ...others] = await context.cookies();
  expect(others).toEqual([]);
  expect(cookie).toMatchObject({ httpOnly: true, sameSite: 'Strict', path: '/api/auth' });
  const readable = await page.evaluate(() => [document.cookie, ...Object.keys({ ...localStorage, ...sessionStorage })]);
  expect(readable.filter((text) => /token|session|refresh/i.test(text))).toEqual([]);
});

test('several tabs of the same user can open and reload at the same time', async ({ page, context }) => {
  const ada = somebody();
  await register(page, ada);
  const tabs = [page, await context.newPage(), await context.newPage(), await context.newPage()];
  for (let round = 0; round < 4; round++) {
    await Promise.all(tabs.map((tab) => tab.goto('/')));
    for (const tab of tabs) await expect(tab.getByRole('complementary').getByText(ada.email)).toBeVisible();
  }
});

test('signing out in one tab signs out the others', async ({ page, context }) => {
  await register(page, somebody());
  await createPortfolio(page, 'Savings');
  const other = await context.newPage();
  await other.goto(page.url());
  await expect(other.getByRole('heading', { level: 1, name: 'Savings' })).toBeVisible();
  await page.getByRole('button', { name: 'Sign out' }).click();
  await expect(other.getByText('You have signed out.')).toBeVisible();
  await expect(other.getByLabel('E-mail')).toHaveValue('');
  await expect(other).toHaveURL('/');
});

test('a session that ends asks for the password and returns to the same page', async ({ page, context }) => {
  const ada = somebody();
  await register(page, ada);
  await createPortfolio(page, 'Savings');
  const address = page.url();
  await context.clearCookies();
  await page.reload();
  await signIn(page, ada);
  await expect(page.getByRole('heading', { level: 1, name: 'Savings' })).toBeVisible();
  expect(page.url()).toBe(address);
});

test('the portfolio of somebody else looks like one that does not exist', async ({ page, browser }) => {
  await register(page, somebody());
  await createPortfolio(page, 'Private savings');
  const address = page.url();

  const stranger = await (await browser.newContext()).newPage();
  await register(stranger, somebody('Mallory'));
  await expect(stranger.getByText('Private savings')).toHaveCount(0);
  await stranger.goto(address);
  await expect(stranger.getByRole('heading', { name: 'This portfolio is not here' })).toBeVisible();
  await expect(stranger.getByText('Private savings')).toHaveCount(0);
});

test('an account, a deposit and an order with the keyboard alone', async ({ page }) => {
  const ada = somebody();
  await page.goto('/register');
  await expect(page.getByLabel('Your name')).toBeFocused();
  await page.keyboard.type(ada.name);
  await page.keyboard.press('Tab');
  await page.keyboard.type(ada.email);
  await page.keyboard.press('Tab');
  await page.keyboard.type(ada.password);
  await page.keyboard.press('Enter');
  await createPortfolio(page, 'Savings');

  await page.getByRole('link', { name: 'Move cash' }).first().focus();
  await page.keyboard.press('Enter');
  await expect(page.getByLabel('Amount')).toBeFocused();
  await page.keyboard.type('5000');
  await page.keyboard.press('Enter');
  await expect(page.getByRole('dialog')).toBeHidden();

  await page.getByRole('link', { name: 'Buy', exact: true }).focus();
  await page.keyboard.press('Enter');
  await expect(page.getByLabel('Stock', { exact: true })).toBeFocused();
  await page.keyboard.press('Escape');
  await expect(page.getByRole('dialog')).toBeHidden();
  await expect(page).not.toHaveURL(/do=/);
  await expect(page.getByRole('link', { name: 'Buy', exact: true })).toBeFocused();
});

test('selecting text with the mouse does not close the panel, and a click outside does', async ({ page }) => {
  await register(page, somebody());
  await createPortfolio(page, 'Savings');
  await deposit(page, '1000');
  await page.getByRole('link', { name: 'Buy', exact: true }).click();
  const shares = page.getByRole('dialog').getByLabel('Shares', { exact: true });
  await shares.fill('12');
  await shares.hover();
  await page.mouse.down();
  await page.mouse.move(20, 300, { steps: 5 });
  await page.mouse.up();
  // What is typed now takes the place of the selected number.
  await page.keyboard.type('30', { delay: 100 });
  await expect(shares).toHaveValue('30');
  await page.mouse.click(20, 300);
  await expect(page.getByRole('dialog')).toBeHidden();
});

test('an order larger than the cash is refused in the words of the server', async ({ page }) => {
  await register(page, somebody());
  await createPortfolio(page, 'Savings');
  await deposit(page, '10');
  await page.getByRole('link', { name: 'Buy', exact: true }).click();
  const sheet = page.getByRole('dialog');
  await sheet.getByLabel('Stock', { exact: true }).fill('AAPL');
  await sheet.getByLabel('Shares', { exact: true }).fill('10');
  await sheet.getByRole('button', { name: 'Buy 10 shares of AAPL' }).click();
  await expect(sheet.getByRole('alert')).toContainText('Insufficient Funds');
});
