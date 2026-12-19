import type { Page } from '@playwright/test';

/**
 * Mocks in-memory de l'API backend AtelierFlow (`http://localhost:8080/api/v1`).
 * L'application Angular appelle l'API par URL absolue ; on intercepte toutes les
 * routes de ce préfixe. L'état (clients, rendez-vous) est conservé en mémoire
 * pour rester cohérent entre list/create/patch au sein d'un même test.
 */

export interface SeedCustomer {
  id: string;
  fullName: string;
  phone: string;
  neighborhoodAddress?: string | null;
  notes?: string | null;
  photoUrl?: string | null;
}

export interface SeedAppointment {
  id: string;
  customerId: string;
  customerName: string;
  orderId?: string | null;
  title: string;
  scheduledAt: string;
  notes?: string | null;
  status: string;
}

export interface SeedModel {
  id: string;
  name: string;
  category: string;
  description?: string | null;
  fabricType?: string | null;
  indicativePrice?: number | null;
  photoUrl?: string | null;
}

export interface SeedOrder {
  id: string;
  orderNumber: string;
  customerId: string;
  customerName: string;
  customerPhone: string;
  status: string;
  agreedPrice: number;
  totalPaid: number;
  remainingBalance: number;
  dueDate?: string | null;
  referencePhotoUrl?: string | null;
  items?: unknown[];
}

export interface SeedMeasurementProfile {
  id: string;
  customerId: string;
  garmentType: string;
  label: string;
  takenAt?: string;
  photoUrl?: string | null;
  measurements: Array<{ name: string; valueCm: number; unit: string }>;
}

export interface MockOptions {
  /** Client déjà présent au chargement de la liste. */
  customers?: SeedCustomer[];
  /** Rendez-vous déjà présents. */
  appointments?: SeedAppointment[];
  /** Modèles déjà présents (écran Modèles & Créations). */
  models?: SeedModel[];
  /** Commandes déjà présentes (écran Commandes & Paiements). */
  orders?: SeedOrder[];
  /** Profils de mensurations déjà présents (écran Mensurations). */
  measurements?: SeedMeasurementProfile[];
  /** Identifiant accepté par le login (identifier : téléphone/email). */
  loginIdentifier?: string;
  /** Mot de passe accepté. */
  loginPassword?: string;
  /** Simuler un rejet du login (pour tester l'affichage d'erreur). */
  loginShouldFail?: boolean;
  /** Simuler un rejet du POST /appointments (scénario offline-first / outbox). */
  failAppointments?: boolean;
  /** Simuler un rejet du GET /appointments. */
  failAppointmentsList?: boolean;
  /** Simuler un rejet de la liste / des créations modèles. */
  failModels?: boolean;
  /** Simuler un rejet de la liste / des créations commandes. */
  failOrders?: boolean;
  /** Simuler un rejet de la liste / des créations profils de mensurations. */
  failMeasurements?: boolean;
}

export const MOCK_USER = {
  id: 'u-1',
  workshopId: 'w-1',
  workshopName: 'Atelier Test',
  fullName: 'Maman Awa',
  phone: '+22507000000',
  email: null,
  role: 'OWNER',
  preferredUiMode: 'SIMPLE',
  currency: 'FCFA'
};

export class MockApi {
  private customers: SeedCustomer[];
  private appointments: SeedAppointment[];
  private models: SeedModel[];
  private orders: SeedOrder[];
  private measurements: SeedMeasurementProfile[];
  private opts: Required<
    Omit<MockOptions, 'customers' | 'appointments' | 'models' | 'orders' | 'measurements'>
  >;

  constructor(opts: MockOptions = {}) {
    this.customers = opts.customers ? [...opts.customers] : [];
    this.appointments = opts.appointments ? [...opts.appointments] : [];
    this.models = opts.models ? [...opts.models] : [];
    this.orders = opts.orders ? [...opts.orders] : [];
    this.measurements = opts.measurements ? [...opts.measurements] : [];
    this.opts = {
      loginIdentifier: opts.loginIdentifier ?? '+22507000000',
      loginPassword: opts.loginPassword ?? 'demo1234',
      loginShouldFail: opts.loginShouldFail ?? false,
      failAppointments: opts.failAppointments ?? false,
      failAppointmentsList: opts.failAppointmentsList ?? false,
      failModels: opts.failModels ?? false,
      failOrders: opts.failOrders ?? false,
      failMeasurements: opts.failMeasurements ?? false
    };
  }

  /** Enregistre l'interception de l'API. À appeler dans `beforeEach`. */
  async setup(page: Page): Promise<void> {
    const prefix = 'http://localhost:8080/api/v1';

    // --- Authentification ---
    await page.route(`${prefix}/auth/login`, async (route) => {
      const body = route.request().postDataJSON() as { identifier?: string; password?: string };
      const ok =
        !this.opts.loginShouldFail &&
        body?.identifier === this.opts.loginIdentifier &&
        body?.password === this.opts.loginPassword;
      await route.fulfill({
        status: ok ? 200 : 401,
        contentType: 'application/json',
        body: ok
          ? JSON.stringify({ accessToken: 'mock-access', refreshToken: 'mock-refresh', user: MOCK_USER })
          : JSON.stringify({ error: 'Identifiants incorrects' })
      });
    });

    await page.route(`${prefix}/auth/register`, async (route) => {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ accessToken: 'mock-access', refreshToken: 'mock-refresh', user: MOCK_USER })
      });
    });

    // --- Clients ---
    await page.route(new RegExp(`${prefix}/customers(\\?|$)`), async (route) => {
      const req = route.request();
      if (req.method() === 'GET') {
        const q = new URL(req.url()).searchParams.get('q')?.toLowerCase() ?? '';
        const list = this.customers.filter(
          (c) => c.fullName.toLowerCase().includes(q) || c.phone.includes(q)
        );
        await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(list) });
        return;
      }
      if (req.method() === 'POST') {
        const payload = req.postDataJSON() as Partial<SeedCustomer>;
        const created: SeedCustomer = {
          id: `c-${Date.now()}-${Math.round(Math.random() * 1e6)}`,
          createdAt: new Date().toISOString(),
          updatedAt: new Date().toISOString(),
          ...payload
        };
        this.customers.push(created);
        await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(created) });
        return;
      }
      await route.fulfill({ status: 405, contentType: 'application/json', body: '{}' });
    });

    // PATCH /customers/:id
    await page.route(new RegExp(`${prefix}/customers/[\\w-]+$`), async (route) => {
      const id = route.request().url().split('/').pop() ?? '';
      const payload = route.request().postDataJSON() as Partial<SeedCustomer>;
      const target = this.customers.find((c) => c.id === id);
      const result = target ? { ...target, ...payload, id } : ({ ...payload, id } as SeedCustomer);
      if (target) Object.assign(target, payload);
      await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(result) });
    });

    // --- Rendez-vous (calendrier) ---
    await page.route(new RegExp(`${prefix}/appointments(\\?|$)`), async (route) => {
      const req = route.request();
      if (req.method() === 'GET') {
        if (this.opts.failAppointmentsList) {
          await route.fulfill({
            status: 500,
            contentType: 'application/json',
            body: JSON.stringify({ error: 'Server unavailable' })
          });
          return;
        }
        await route.fulfill({
          status: 200,
          contentType: 'application/json',
          body: JSON.stringify(this.appointments)
        });
        return;
      }
      if (req.method() === 'POST') {
        if (this.opts.failAppointments) {
          await route.fulfill({
            status: 500,
            contentType: 'application/json',
            body: JSON.stringify({ error: 'Server unavailable' })
          });
          return;
        }
        const payload = req.postDataJSON() as Omit<SeedAppointment, 'id' | 'customerName'>;
        const client = this.customers.find((c) => c.id === payload.customerId);
        const created: SeedAppointment = {
          id: `a-${Date.now()}`,
          customerName: client?.fullName ?? 'Client',
          status: 'SCHEDULED',
          ...payload
        };
        this.appointments.push(created);
        await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(created) });
        return;
      }
      await route.fulfill({ status: 405, contentType: 'application/json', body: '{}' });
    });

    // --- Modèles & Créations ---
    await page.route(new RegExp(`${prefix}/models(\\?|$)`), async (route) => {
      const req = route.request();
      if (req.method() === 'GET') {
        if (this.opts.failModels) {
          await route.fulfill({
            status: 500,
            contentType: 'application/json',
            body: JSON.stringify({ error: 'Server unavailable' })
          });
          return;
        }
        await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(this.models) });
        return;
      }
      if (req.method() === 'POST') {
        if (this.opts.failModels) {
          await route.fulfill({
            status: 500,
            contentType: 'application/json',
            body: JSON.stringify({ error: 'Server unavailable' })
          });
          return;
        }
        const payload = req.postDataJSON() as Partial<SeedModel>;
        const created: SeedModel = {
          id: `m-${Date.now()}-${Math.round(Math.random() * 1e6)}`,
          workshopId: MOCK_USER.workshopId,
          createdAt: new Date().toISOString(),
          updatedAt: new Date().toISOString(),
          ...payload
        };
        this.models.push(created);
        await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(created) });
        return;
      }
      await route.fulfill({ status: 405, contentType: 'application/json', body: '{}' });
    });

    // PATCH /models/:id (photo upload après création)
    await page.route(new RegExp(`${prefix}/models/[\\w-]+$`), async (route) => {
      const id = route.request().url().split('/').pop() ?? '';
      const payload = route.request().postDataJSON() as Partial<SeedModel>;
      const target = this.models.find((m) => m.id === id);
      const result = target ? { ...target, ...payload, id } : ({ ...payload, id } as SeedModel);
      if (target) Object.assign(target, payload);
      await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(result) });
    });

    // --- Commandes & Paiements ---
    await page.route(new RegExp(`${prefix}/orders(\\?|$)`), async (route) => {
      const req = route.request();
      if (req.method() === 'GET') {
        if (this.opts.failOrders) {
          await route.fulfill({
            status: 500,
            contentType: 'application/json',
            body: JSON.stringify({ error: 'Server unavailable' })
          });
          return;
        }
        await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(this.orders) });
        return;
      }
      if (req.method() === 'POST') {
        if (this.opts.failOrders) {
          await route.fulfill({
            status: 500,
            contentType: 'application/json',
            body: JSON.stringify({ error: 'Server unavailable' })
          });
          return;
        }
        const payload = req.postDataJSON() as Partial<SeedOrder>;
        const client = this.customers.find((c) => c.id === payload.customerId);
        const agreedPrice = Number(payload.agreedPrice ?? 0);
        const totalPaid = Number(payload.initialDeposit ?? 0);
        const created: SeedOrder = {
          id: `o-${Date.now()}-${Math.round(Math.random() * 1e6)}`,
          orderNumber: `AF-0${String(this.orders.length + 1).padStart(4, '0')}`,
          customerId: payload.customerId ?? 'c-unknown',
          customerName: client?.fullName ?? 'Client',
          customerPhone: client?.phone ?? '—',
          status: 'NEW',
          agreedPrice,
          totalPaid,
          remainingBalance: Math.max(agreedPrice - totalPaid, 0),
          dueDate: payload.dueDate ?? null,
          referencePhotoUrl: (payload as { referencePhotoUrl?: string | null }).referencePhotoUrl ?? null,
          specialInstructions: (payload as { specialInstructions?: string | null }).specialInstructions ?? null,
          items: (payload as { items?: unknown[] }).items ?? []
        };
        this.orders.push(created);
        await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(created) });
        return;
      }
      await route.fulfill({ status: 405, contentType: 'application/json', body: '{}' });
    });

    // --- Mensurations ---
    await page.route(new RegExp(`${prefix}/measurements(\\?|$)`), async (route) => {
      const req = route.request();
      if (req.method() === 'GET') {
        if (this.opts.failMeasurements) {
          await route.fulfill({
            status: 500,
            contentType: 'application/json',
            body: JSON.stringify({ error: 'Server unavailable' })
          });
          return;
        }
        await route.fulfill({
          status: 200,
          contentType: 'application/json',
          body: JSON.stringify(this.measurements)
        });
        return;
      }
      if (req.method() === 'POST') {
        if (this.opts.failMeasurements) {
          await route.fulfill({
            status: 500,
            contentType: 'application/json',
            body: JSON.stringify({ error: 'Server unavailable' })
          });
          return;
        }
        const payload = req.postDataJSON() as Partial<SeedMeasurementProfile>;
        const created: SeedMeasurementProfile = {
          id: `me-${Date.now()}-${Math.round(Math.random() * 1e6)}`,
          customerId: payload.customerId ?? 'c-unknown',
          garmentType: payload.garmentType ?? 'SOUCKSÉ',
          label: payload.label ?? '',
          takenAt: new Date().toISOString(),
          photoUrl: (payload as { photoUrl?: string | null }).photoUrl ?? null,
          measurements: (payload as { measurements?: SeedMeasurementProfile['measurements'] }).measurements ?? []
        };
        this.measurements.push(created);
        await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(created) });
        return;
      }
      await route.fulfill({ status: 405, contentType: 'application/json', body: '{}' });
    });

    // --- Profils de mensurations par client (liste + création) ---
    // Le frontend appelle /customers/{id}/measurements pour lister et créer ;
    // le mock conserve l'état global this.measurements et filtre par client.
    await page.route(new RegExp(`${prefix}/customers/[\\w-]+/measurements(\\?|$)`), async (route) => {
      const req = route.request();
      const id = req.url().split('/').slice(-2, -1)[0] ?? '';
      if (req.method() === 'GET') {
        await route.fulfill({
          status: 200,
          contentType: 'application/json',
          body: JSON.stringify(this.measurements.filter((m) => m.customerId === id))
        });
        return;
      }
      if (req.method() === 'POST') {
        if (this.opts.failMeasurements) {
          await route.fulfill({
            status: 500,
            contentType: 'application/json',
            body: JSON.stringify({ error: 'Server unavailable' })
          });
          return;
        }
        const payload = req.postDataJSON() as Partial<SeedMeasurementProfile>;
        const created: SeedMeasurementProfile = {
          id: `me-${Date.now()}-${Math.round(Math.random() * 1e6)}`,
          customerId: id,
          garmentType: payload.garmentType ?? 'SOUEKSÉ',
          label: payload.label ?? '',
          takenAt: new Date().toISOString(),
          photoUrl: (payload as { photoUrl?: string | null }).photoUrl ?? null,
          measurements: (payload as { measurements?: SeedMeasurementProfile['measurements'] }).measurements ?? []
        };
        this.measurements.push(created);
        await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(created) });
        return;
      }
      await route.fulfill({ status: 405, contentType: 'application/json', body: '{}' });
    });

    // PATCH /measurements/:id (photo upload après création)
    await page.route(new RegExp(`${prefix}/measurements/[\\w-]+$`), async (route) => {
      const id = route.request().url().split('/').pop() ?? '';
      const payload = route.request().postDataJSON() as Partial<SeedMeasurementProfile>;
      const target = this.measurements.find((m) => m.id === id);
      const result = target ? { ...target, ...payload, id } : ({ ...payload, id } as SeedMeasurementProfile);
      if (target) Object.assign(target, payload);
      await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(result) });
    });

    // --- Upload de fichiers (photo) ---
    await page.route(`${prefix}/files`, async (route) => {
      const req = route.request();
      if (req.method() !== 'POST') {
        await route.fulfill({ status: 405, contentType: 'application/json', body: '{}' });
        return;
      }
      const id = `f-${Date.now()}`;
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ id, url: `/files/${MOCK_USER.workshopId}/${id}.jpg`, fileName: id, sizeBytes: 1024 })
      });
    });

    // --- Synchronisation (offline-first) ---
    await page.route(`${prefix}/sync/push`, async (route) => {
      const ops = (route.request().postDataJSON() as unknown[]) ?? [];
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify(ops.map((o) => ({ operationId: (o as { operationId: string }).operationId, status: 'APPLIED' })))
      });
    });

    await page.route(`${prefix}/sync/pull`, async (route) => {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          serverTimestamp: new Date().toISOString(),
          customers: this.customers,
          models: this.models,
          orders: this.orders,
          appointments: this.appointments,
          measurements: this.measurements
        })
      });
    });

    // Toute autre route de l'API → 404 JSON (évite un accès réseau réel).
    // Le prédicat reçoit un objet URL (pas une chaîne) ; on lit url.href.
    await page.route(
      (url) => {
        const href = url.href;
        if (!href.startsWith(prefix)) return false;
        const path = href.slice(prefix.length).split('?')[0];
        const known =
          /^\/auth\/(login|register)$/.test(path) ||
          /^\/customers$/.test(path) ||
          /^\/customers\/[\w-]+$/.test(path) ||
          /^\/customers\/[\w-]+\/measurements$/.test(path) ||
          /^\/appointments$/.test(path) ||
          /^\/orders$/.test(path) ||
          /^\/models$/.test(path) ||
          /^\/models\/[\w-]+$/.test(path) ||
          /^\/measurements$/.test(path) ||
          /^\/measurements\/[\w-]+$/.test(path) ||
          /^\/files$/.test(path) ||
          /^\/sync\/(push|pull)$/.test(path);
        return !known;
      },
      async (route) => {
        await route.fulfill({
          status: 404,
          contentType: 'application/json',
          body: JSON.stringify({ error: `No mock for ${route.request().url()}` })
        });
      }
    );
  }

  /** Pré-charge le localStorage du contexte pour naviguer directement sur une route protégée. */
  async seedSession(page: Page, opts?: { uiMode?: 'SIMPLE' | 'ATELIER' }): Promise<void> {
    const user = { ...MOCK_USER, preferredUiMode: opts?.uiMode ?? MOCK_USER.preferredUiMode };
    // Le 3e argument d'addInitScript est sérialisé par Playwright puis dé-sérialisé
    // à l'arrivée : `raw` est donc déjà l'objet user, on le ré-encode une seule fois.
    await page.addInitScript((raw) => {
      const u = raw as Record<string, unknown>;
      localStorage.setItem('af_access_token', 'mock-access');
      localStorage.setItem('af_refresh_token', 'mock-refresh');
      localStorage.setItem('af_user', JSON.stringify(u));
    }, user);
  }
}

/** Petit helper : une image JPEG 1×1 en dataURL (pour tester l'upload photo). */
export const TINY_PNG =
  'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+M9QDwAEhX9jTeykZQAAAABJRU5ErkJggg==';
