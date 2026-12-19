import { defineConfig } from '@playwright/test';
import { join } from 'node:path';

// `process.cwd()` est le répertoire du config quand on lance
// `npx playwright test` depuis frontend/. On évite import.meta.url :
// le fichier est chargé en CJS par Playwright (pas de "type": "module").
const ROOT = process.cwd();

export default defineConfig({
  testDir: join(ROOT, 'e2e', 'specs'),
  timeout: 60_000,
  expect: { timeout: 10_000 },
  fullyParallel: false,
  workers: 1,
  retries: 0,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL: 'http://localhost:4321',
    headless: true,
    viewport: { width: 1280, height: 800 },
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure'
  },
  projects: [
    {
      name: 'chromium',
      use: { browserName: 'chromium' }
    }
  ],
  // Lance un petit serveur statique sur le build Angular,
  // avec fallback SPA pour les routes client-side.
  webServer: {
    command: 'node e2e/serve.mjs',
    url: 'http://localhost:4321',
    cwd: ROOT,
    reuseExistingServer: false,
    timeout: 30_000
  }
});
