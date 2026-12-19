import { test, expect } from '@playwright/test';
import { MockApi } from '../api-mocks';

test.describe('Accueil', () => {
  test('affiche les tuiles du mode Simple et le badge de synchronisation', async ({ page }) => {
    const mock = new MockApi();
    await mock.setup(page);
    await mock.seedSession(page);
    await page.goto('/');

    await expect(page.getByRole('heading', { name: 'Bonjour Maman Awa' })).toBeVisible();
    // Tuiles du mode Simple
    await expect(page.locator('.tile-title', { hasText: 'Clients' })).toBeVisible();
    await expect(page.locator('.tile-title', { hasText: 'Mensurations' })).toBeVisible();
    await expect(page.locator('.tile-title', { hasText: 'Calendrier' })).toBeVisible();
    // Pas de tuiles Atelier en mode Simple
    await expect(page.locator('.tile-title', { hasText: 'Production' })).toHaveCount(0);
    // Badge de synchronisation (en ligne)
    await expect(page.locator('.sync-badge')).toContainText('Synchronisé');
  });

  test('la bascule de mode révèle les tuiles Atelier', async ({ page }) => {
    const mock = new MockApi();
    await mock.setup(page);
    await mock.seedSession(page, { uiMode: 'ATELIER' });
    await page.goto('/');

    await expect(page.locator('.tile-title', { hasText: 'Production' })).toBeVisible();
    await expect(page.locator('.tile-title', { hasText: 'Stocks' })).toBeVisible();
  });

  test('une tuile Clients mène à l’écran Clients', async ({ page }) => {
    const mock = new MockApi({ customers: [{ id: 'c-1', fullName: 'Koffi', phone: '+22505050505' }] });
    await mock.setup(page);
    await mock.seedSession(page);
    await page.goto('/');

    await page.locator('a.tile-btn').filter({ hasText: 'Clients' }).click();
    await expect(page).toHaveURL(/\/customers$/);
    await expect(page.locator('.cust-name').filter({ hasText: 'Koffi' })).toBeVisible();
  });
});
