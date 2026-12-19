import { test, expect } from '@playwright/test';
import { MockApi } from '../api-mocks';

const LOGIN_ID = '+22507000000';
const LOGIN_PWD = 'demo1234';

test.describe('Authentification', () => {
  test('redirige un visiteur non connecté vers /login', async ({ page }) => {
    const mock = new MockApi();
    await mock.setup(page);
    await page.goto('/customers');
    await expect(page).toHaveURL(/\/login$/);
    await expect(page.getByRole('heading', { name: 'AtelierFlow' })).toBeVisible();
  });

  test('se connecte avec de bonnes identifiants et revient à l’accueil', async ({ page }) => {
    const mock = new MockApi();
    await mock.setup(page);
    await page.goto('/login');

    await page.fill('#identifier', LOGIN_ID);
    await page.fill('#password', LOGIN_PWD);
    await page.getByRole('button', { name: 'Se connecter' }).click();

    await expect(page).toHaveURL(/\/$/);
    await expect(page.getByRole('heading', { name: 'Bonjour Maman Awa' })).toBeVisible();
  });

  test('affiche une erreur avec de mauvais identifiants', async ({ page }) => {
    const mock = new MockApi({ loginShouldFail: true });
    await mock.setup(page);
    await page.goto('/login');

    await page.fill('#identifier', LOGIN_ID);
    await page.fill('#password', 'mauvais');
    await page.getByRole('button', { name: 'Se connecter' }).click();

    await expect(page.locator('.af-alert-error')).toHaveText('Identifiants incorrects');
    await expect(page).toHaveURL(/\/login$/);
  });
});
