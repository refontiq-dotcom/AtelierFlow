import { test, expect } from '@playwright/test';
import { MockApi, TINY_PNG } from '../api-mocks';

test.describe('Clients', () => {
  test('liste des clients pré-existants, avec photo quand photoUrl est renseigné', async ({ page }) => {
    const mock = new MockApi({
      customers: [
        { id: 'c-1', fullName: 'Aïcha Koné', phone: '+22501010101', photoUrl: '/files/w-1/f-1.jpg' },
        { id: 'c-2', fullName: 'Yao Kouassi', phone: '+22502020202' }
      ]
    });
    await mock.setup(page);
    await mock.seedSession(page);
    await page.goto('/customers');

    await expect(page.locator('.cust-name').filter({ hasText: 'Aïcha Koné' })).toBeVisible();
    await expect(page.locator('.cust-name').filter({ hasText: 'Yao Kouassi' })).toBeVisible();

    // Seule la carte d'Aïcha porte une photo
    const photoCard = page.locator('.customer-card').filter({ hasText: 'Aïcha Koné' });
    await expect(photoCard.locator('img.customer-photo')).toBeVisible();
    const plainCard = page.locator('.customer-card').filter({ hasText: 'Yao Kouassi' });
    await expect(plainCard.locator('img.customer-photo')).toHaveCount(0);
  });

  test('recherche par nom filtre la liste', async ({ page }) => {
    const mock = new MockApi({
      customers: [
        { id: 'c-1', fullName: 'Aïcha Koné', phone: '+22501010101' },
        { id: 'c-2', fullName: 'Yao Kouassi', phone: '+22502020202' }
      ]
    });
    await mock.setup(page);
    await mock.seedSession(page);
    await page.goto('/customers');

    await page.fill('input[type="search"]', 'Yao');
    await expect(page.locator('.cust-name').filter({ hasText: 'Yao Kouassi' })).toBeVisible();
    await expect(page.locator('.cust-name').filter({ hasText: 'Aïcha Koné' })).toHaveCount(0);
  });

  test('crée un client via le formulaire', async ({ page }) => {
    const mock = new MockApi();
    await mock.setup(page);
    await mock.seedSession(page);
    await page.goto('/customers');

    await page.getByRole('button', { name: '+ Nouveau client' }).click();
    await page.fill('input[name="fullName"]', 'Fatou N’Diaye');
    await page.fill('input[name="phone"]', '+22503030303');
    await page.fill('input[name="address"]', 'Cocody');
    await page.getByRole('button', { name: 'Enregistrer le client' }).click();

    // Le formulaire se referme et la nouvelle carte apparaît (via le rechargement de la liste)
    await expect(page.locator('.cust-name').filter({ hasText: 'Fatou N’Diaye' })).toBeVisible();
  });

  test('le champ photo est présent et l’image testée est disponible', async ({ page }) => {
    // Sur le web, le bouton « Prendre une photo » bascule sur un sélecteur de fichier
    // mobile (plugin Capacitor). On vérifie ici l'existence du champ et que la
    // constante d'image de test est une dataURL valide (utilisable en mobile).
    expect(TINY_PNG.startsWith('data:image/')).toBe(true);

    const mock = new MockApi();
    await mock.setup(page);
    await mock.seedSession(page);
    await page.goto('/customers');

    await page.getByRole('button', { name: '+ Nouveau client' }).click();
    await expect(page.getByRole('button', { name: '📷 Prendre une photo' })).toBeVisible();
  });
});
