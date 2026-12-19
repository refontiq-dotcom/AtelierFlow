import type { Page } from '@playwright/test';

/**
 * Pré-alimente la base Dexie (`AtelierFlowOfflineDB`) depuis le contexte
 * navigateur, via l'API IndexedDB native. Le schéma reproduit exactement
 * `version(1).stores(...)` du service OfflineDbService.
 *
 * Stratégie déterministe (les profils Chromium de Playwright persistent
 * l'IndexedDB au disque et peuvent contenir des bases orphelines, par
 * exemple à un schéma v10 que le v1 de l'application ne peut plus ouvrir) :
 *   1. `seedIndexedDB` charge une page HTML brute servie sur l'origine de
 *      l'application (route Playwright) : ce n'est pas `about:blank`, qui
 *      interdit l'API IndexedDB (SecurityError), et ce n'est pas le SPA
 *      Angular, qui ouvrirait Dexie et bloquerait la suppression. Le
 *      déchargement du document applicatif ferme au passage les connexions
 *      Dexie (sinon `deleteDatabase` resterait bloqué).
 *   2. suppression de la base existante (réessais si un handle subsiste),
 *   3. réouverture en v1 et création des 6 stores dans `onupgradeneeded`,
 *   4. insertion des données de seed.
 */
export interface IdbSeed {
  customers?: Record<string, unknown>[];
  appointments?: Record<string, unknown>[];
}

// Schéma identique à OfflineDbService : stores, keyPath et index.
const SCHEMA: Array<[string, string, string[]]> = [
  ['customers', 'id', ['fullName', 'phone']],
  ['models', 'id', ['name', 'category']],
  ['orders', 'id', ['orderNumber', 'customerId', 'status', 'dueDate']],
  ['appointments', 'id', ['customerId', 'scheduledAt', 'status']],
  ['measurements', 'id', ['customerId', 'garmentType', 'takenAt']],
  ['syncOutbox', 'operationId', ['entityType', 'status', 'clientTimestamp']]
];

/** Exécuté DANS le navigateur : réinitialise la base puis applique le seed. */
async function resetAndSeedInPage(args: {
  seed: IdbSeed;
  schema: Array<[string, string, string[]]>;
}): Promise<void> {
  const { seed, schema } = args;
  const dbName = 'AtelierFlowOfflineDB';

  // 1) Suppression de la base (réessais : un handle résiduel peut bloquer).
  for (let i = 0; i < 10; i++) {
    const del = indexedDB.deleteDatabase(dbName);
    const outcome: string = await new Promise((resolve) => {
      del.onblocked = () => resolve('blocked');
      del.onsuccess = () => resolve('success');
      del.onerror = () => resolve('error');
      setTimeout(() => resolve('timeout'), 2000);
    });
    if (outcome !== 'blocked' && outcome !== 'timeout') break;
    await new Promise((r) => setTimeout(r, 300));
  }

  // 2) Ouverture en v1 avec création des stores (toujours un upgrade neuf).
  const db = await new Promise<IDBDatabase>((resolve, reject) => {
    const req = indexedDB.open(dbName, 1);
    req.onupgradeneeded = () => {
      const d = req.result;
      for (const [store, keyPath, indexes] of schema) {
        if (!d.objectStoreNames.contains(store)) {
          const os = d.createObjectStore(store, { keyPath });
          for (const idx of indexes) os.createIndex(idx, idx, { unique: false });
        }
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });

  // 3) Insertion du seed.
  try {
    if (seed.customers?.length || seed.appointments?.length) {
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(['customers', 'appointments'], 'readwrite');
        for (const c of seed.customers ?? []) tx.objectStore('customers').put(c);
        for (const a of seed.appointments ?? []) tx.objectStore('appointments').put(a);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error);
      });
    }
  } finally {
    db.close();
  }
}

export async function seedIndexedDB(page: Page, seed: IdbSeed): Promise<void> {
  // Ne sert qu'une page brute (sans le bundle Angular) sur l'origine de
  // l'application : l'API IndexedDB y reste autorisée (contrairement à
  // `about:blank`, qui la refuse par SecurityError), et le SPA y n'ouvre
  // donc pas Dexie, ce qui débloque `deleteDatabase`.
  await page.route('**/seed-e2e.html', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'text/html; charset=utf-8',
      body:
        '<!doctype html><html><head><meta charset="utf-8"><title>e2e seed</title></head><body></body></html>'
    });
  });
  try {
    // Navigue hors du SPA (le déchargement ferme les connexions Dexie),
    // sur une vraie origine (IndexedDB accessible), puis réinitialise la base.
    await page.goto('/seed-e2e.html');
    await page.evaluate(resetAndSeedInPage, { seed, schema: SCHEMA });
  } finally {
    await page.unroute('**/seed-e2e.html');
  }
}

/**
 * Lit toutes les lignes d'un store, pour vérifier un outbox écrit côté
 * application. La page de l'application y est ouverte (le spec l'est resté),
 * ce qui garantit l'accès à l'API IndexedDB ; l'ouverture sans montée de
 * version ne se fait jamais bloquer par la connexion Dexie de l'app.
 */
export async function readStore(page: Page, store: string): Promise<Record<string, unknown>[]> {
  return page.evaluate(
    (storeName: string) =>
      new Promise<Record<string, unknown>[]>((resolve, reject) => {
        const req = indexedDB.open('AtelierFlowOfflineDB');
        req.onsuccess = () => {
          const db = req.result;
          const r = db.transaction([storeName], 'readonly').objectStore(storeName).getAll();
          r.onsuccess = () => {
            db.close();
            resolve(r.result as Record<string, unknown>[]);
          };
          r.onerror = () => {
            db.close();
            reject(r.error);
          };
        };
        req.onerror = () => reject(req.error);
      }),
    store
  );
}
