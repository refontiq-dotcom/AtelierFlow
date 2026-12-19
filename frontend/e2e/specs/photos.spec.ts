import { test, expect } from '@playwright/test';
import { MockApi } from '../api-mocks';

/**
 * Branchement photo sur les écrans Modèles / Commandes / Mensurations :
 * - bouton « 📷 Prendre une photo » dans chaque formulaire ;
 * - aperçu dans les cartes quand photoUrl / referencePhotoUrl est renseigné.
 * (L'image pointée vers /files/... renvoie 404 via le catch-all du mock,
 * ce qui suffit : Playwright vérifie la visibilité de l'élément <img>,
 * pas le chargement de la ressource — même pattern que customers.spec.ts.)
 */
test.describe('Photos (Modèles / Commandes / Mensurations)', () => {
  test('Modèles : aperçu photo dans la carte + bouton photo dans le formulaire', async ({ page }) => {
    const mock = new MockApi({
      models: [
        {
          id: 'm-1',
          name: 'Boubou Brodé Royal',
          category: 'Tenue de cérémonie',
          fabricType: 'Bazin riche',
          indicativePrice: 150000,
          photoUrl: '/files/w-1/f-model-1.jpg'
        },
        { id: 'm-2', name: 'Chemise Wax', category: 'Chemise' }
      ]
    });
    await mock.setup(page);
    await mock.seedSession(page);
    await page.goto('/models');

    const photoCard = page.locator('.model-card').filter({ hasText: 'Boubou Brodé Royal' });
    await expect(photoCard.locator('img.model-photo')).toBeVisible();
    const plainCard = page.locator('.model-card').filter({ hasText: 'Chemise Wax' });
    await expect(plainCard.locator('img.model-photo')).toHaveCount(0);

    await page.getByRole('button', { name: '+ Nouveau modèle' }).click();
    await expect(page.getByRole('button', { name: '📷 Prendre une photo' })).toBeVisible();
  });

  test('Commandes : aperçu photo de référence dans la carte + bouton photo dans le formulaire', async ({
    page
  }) => {
    const mock = new MockApi({
      customers: [{ id: 'c-1', fullName: 'Aïcha Koné', phone: '+22501010101' }],
      orders: [
        {
          id: 'o-1',
          orderNumber: 'AF-0001',
          customerId: 'c-1',
          customerName: 'Aïcha Koné',
          customerPhone: '+22501010101',
          status: 'NEW',
          agreedPrice: 80000,
          totalPaid: 40000,
          remainingBalance: 40000,
          referencePhotoUrl: '/files/w-1/f-order-1.jpg'
        },
        {
          id: 'o-2',
          orderNumber: 'AF-0002',
          customerId: 'c-1',
          customerName: 'Aïcha Koné',
          customerPhone: '+22501010101',
          status: 'IN_PRODUCTION',
          agreedPrice: 60000,
          totalPaid: 60000,
          remainingBalance: 0
        }
      ]
    });
    await mock.setup(page);
    await mock.seedSession(page);
    await page.goto('/orders');

    const photoCard = page.locator('.order-card').filter({ hasText: 'AF-0001' });
    await expect(photoCard.locator('img.order-photo')).toBeVisible();
    const plainCard = page.locator('.order-card').filter({ hasText: 'AF-0002' });
    await expect(plainCard.locator('img.order-photo')).toHaveCount(0);

    await page.getByRole('button', { name: '+ Nouvelle commande' }).click();
    await expect(page.getByRole('button', { name: '📷 Prendre une photo' })).toBeVisible();
  });

  test('Mensurations : aperçu photo dans la fiche + bouton photo dans le formulaire', async ({
    page
  }) => {
    const mock = new MockApi({
      customers: [{ id: 'c-1', fullName: 'Aïcha Koné', phone: '+22501010101' }],
      measurements: [
        {
          id: 'me-1',
          customerId: 'c-1',
          garmentType: 'Robe',
          label: 'Robe mariage',
          photoUrl: '/files/w-1/f-measure-1.jpg',
          measurements: [
            { name: 'Tour de poitrine', valueCm: 92, unit: 'cm' },
            { name: 'Tour de taille', valueCm: 70, unit: 'cm' }
          ]
        },
        {
          id: 'me-2',
          customerId: 'c-1',
          garmentType: 'Chemise',
          label: 'Chemise travail',
          measurements: [{ name: 'Longueur de manche', valueCm: 62, unit: 'cm' }]
        }
      ]
    });
    await mock.setup(page);
    await mock.seedSession(page);
    await page.goto('/measurements');

    await page.selectOption('select', 'c-1');

    const photoCard = page.locator('.profile-card').filter({ hasText: 'Robe mariage' });
    await expect(photoCard.locator('img.profile-photo')).toBeVisible();
    const plainCard = page.locator('.profile-card').filter({ hasText: 'Chemise travail' });
    await expect(plainCard.locator('img.profile-photo')).toHaveCount(0);

    await page.getByRole('button', { name: '+ Nouvelle série' }).click();
    await expect(page.getByRole('button', { name: '📷 Prendre une photo' })).toBeVisible();
  });
});
