import { test, expect } from '@playwright/test';
import { MockApi } from '../api-mocks';
import { seedIndexedDB, readStore } from '../idb-seed';

const NEXT_MONTH = new Date(Date.now() + 30 * 86400e3).toISOString();
const NEXT_MONTH_2 = new Date(Date.now() + 60 * 86400e3).toISOString();

test.describe('Calendrier', () => {
  test('lit d’abord les rendez-vous depuis IndexedDB (chemin offline-first)', async ({ page }) => {
    const mock = new MockApi({
      customers: [{ id: 'c-1', fullName: 'Koffi', phone: '+22505050505' }],
      // Serveur volontairement vide : les données affichées ne peuvent venir que d'IndexedDB
      appointments: []
    });
    await mock.setup(page);
    await mock.seedSession(page);

    // 1re navigation : ouvre la base Dexie (schéma v1)
    await page.goto('/');
    await seedIndexedDB(page, {
      customers: [{ id: 'c-1', fullName: 'Koffi', phone: '+22505050505', createdAt: NEXT_MONTH, updatedAt: NEXT_MONTH }],
      appointments: [
        {
          id: 'a-local',
          customerId: 'c-1',
          customerName: 'Koffi',
          title: 'Essayage robe',
          scheduledAt: NEXT_MONTH,
          status: 'SCHEDULED',
          createdAt: NEXT_MONTH,
          updatedAt: NEXT_MONTH
        }
      ]
    });

    await page.goto('/calendar');
    // Le rendez-vous local est affiché alors que le mock serveur n'en a aucun
    await expect(page.locator('.appt-title').filter({ hasText: 'Essayage robe' })).toBeVisible();
    await expect(page.locator('.appt-status').filter({ hasText: 'Planifié' })).toBeVisible();
    // La liste des clients provient aussi du cache local
    await expect(page.locator('.sync-status')).toBeVisible();
  });

  test('hors-ligne : le rendez-vous est rangé dans l’outbox et affiché localement', async ({ page }) => {
    const mock = new MockApi({
      customers: [{ id: 'c-1', fullName: 'Koffi', phone: '+22505050505' }],
      failAppointments: true // le POST /appointments échoue → chemin outbox
    });
    await mock.setup(page);
    await mock.seedSession(page);

    await page.goto('/');
    await seedIndexedDB(page, {
      customers: [{ id: 'c-1', fullName: 'Koffi', phone: '+22505050505', createdAt: NEXT_MONTH, updatedAt: NEXT_MONTH }],
      appointments: []
    });

    await page.goto('/calendar');
    await page.getByRole('button', { name: '+ Nouveau rendez-vous' }).click();

    // Sélection du client dans le <select> (nom + téléphone comme libellé)
    await page.selectOption('select[name="customerId"]', 'c-1');
    await page.fill('input[name="scheduledAt"]', NEXT_MONTH.slice(0, 16));
    await page.fill('input[name="title"]', 'RDV hors-ligne');
    await page.getByRole('button', { name: 'Enregistrer le rendez-vous' }).click();

    // Message de confirmation « hors ligne »
    await expect(page.locator('.af-alert-success')).toContainText('Hors ligne');
    // L'affichage local immédiat
    await expect(page.locator('.appt-title').filter({ hasText: 'RDV hors-ligne' })).toBeVisible();

    // La mutation est bien rangée dans l'outbox (entityType APPOINTMENT, PENDING)
    const outbox = await readStore(page, 'syncOutbox');
    expect(outbox).toHaveLength(1);
    expect(outbox[0]).toMatchObject({ entityType: 'APPOINTMENT', action: 'CREATE', status: 'PENDING' });
  });
});
