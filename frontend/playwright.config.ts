import { type PlaywrightTestConfig, defineConfig } from '@playwright/test';

// Drives the real application: the backend must be running on http://localhost:8081 (see README.md).
// It uses the Chrome installed on the computer, so there is no browser to download.
const sizes = {
  phone: { viewport: { width: 390, height: 844 }, hasTouch: true, isMobile: true },
  tablet: { viewport: { width: 820, height: 1180 }, hasTouch: true },
  desktop: { viewport: { width: 1440, height: 900 } },
};

const looks: NonNullable<PlaywrightTestConfig['projects']> = Object.entries(sizes).flatMap(([size, use]) =>
  (['light', 'dark'] as const).map((colorScheme) => ({
    name: `${size}-${colorScheme}`,
    testMatch: 'journey.spec.ts',
    use: { ...use, colorScheme },
  })),
);

export default defineConfig({
  testDir: 'e2e',
  fullyParallel: true,
  workers: 3,
  timeout: 60_000,
  expect: { timeout: 8_000 },
  reporter: 'list',
  use: { baseURL: 'http://localhost:5173', channel: 'chrome', screenshot: 'only-on-failure' },
  projects: [...looks, { name: 'behaviour', testIgnore: 'journey.spec.ts', use: sizes.desktop }],
  webServer: { command: 'npm run dev', url: 'http://localhost:5173', reuseExistingServer: true },
});
