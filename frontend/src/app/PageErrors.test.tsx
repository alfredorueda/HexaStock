import { render, screen } from '@testing-library/react';
import { PageErrors } from './PageErrors';

function Broken(): never {
  throw new TypeError('Failed to fetch dynamically imported module');
}

it('says that a page could not be opened, and tries again at another address', () => {
  vi.spyOn(console, 'error').mockImplementation(() => undefined);
  const { rerender } = render(
    <PageErrors address="/portfolios/p1/statistics">
      <Broken />
    </PageErrors>,
  );
  expect(screen.getByText('This page could not be opened')).toBeVisible();
  expect(screen.getByRole('button', { name: 'Try again' })).toBeVisible();

  rerender(
    <PageErrors address="/">
      <p>All portfolios</p>
    </PageErrors>,
  );
  expect(screen.getByText('All portfolios')).toBeVisible();
});
