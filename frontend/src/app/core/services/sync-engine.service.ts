import { Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Network } from '@capacitor/network';
import { firstValueFrom } from 'rxjs';
import { OfflineDbService } from './offline-db.service';
import { AuthService } from './auth.service';
import { Appointment, ClothingModel, Customer, MeasurementProfile, Order } from '../models/operations.models';
import { API_BASE_URL } from '../config';

interface PushResult {
  operationId: string;
  status: 'APPLIED' | 'ALREADY_APPLIED' | 'ERROR';
  message?: string;
}

interface PullResponse {
  serverTimestamp: string;
  customers: Customer[];
  models: ClothingModel[];
  orders: Order[];
  appointments: Appointment[];
  measurements: MeasurementProfile[];
}

@Injectable({ providedIn: 'root' })
export class SyncEngineService {
  private readonly apiBase = `${API_BASE_URL}/sync`;

  readonly isOnline = signal(navigator.onLine);
  readonly pendingCount = signal(0);
  readonly syncErrorCount = signal(0);
  readonly isSyncing = signal(false);
  readonly lastSyncAt = signal<string | null>(null);

  constructor(
    private readonly http: HttpClient,
    private readonly offlineDb: OfflineDbService,
    private readonly auth: AuthService
  ) {
    this.initNetworkListeners();
    this.refreshCounts();
  }

  private async initNetworkListeners(): Promise<void> {
    try {
      const status = await Network.getStatus();
      this.isOnline.set(status.connected);
      Network.addListener('networkStatusChange', (s) => {
        this.isOnline.set(s.connected);
        if (s.connected) {
          void this.syncNow();
        }
      });
    } catch {
      window.addEventListener('online', () => {
        this.isOnline.set(true);
        void this.syncNow();
      });
      window.addEventListener('offline', () => this.isOnline.set(false));
    }
  }

  async refreshCounts(): Promise<void> {
    const ops = await this.offlineDb.pendingOperations();
    this.pendingCount.set(ops.length);
    this.syncErrorCount.set(ops.filter((o) => o.status === 'ERROR').length);
  }

  async syncNow(): Promise<void> {
    if (!this.isOnline() || this.isSyncing() || !this.auth.isAuthenticated()) return;
    const workshopId = this.auth.user()?.workshopId;
    if (!workshopId) return;
    const workshopDb = this.offlineDb.db;
    const isSameWorkshopSession = () =>
      this.auth.isAuthenticated() && this.auth.user()?.workshopId === workshopId;

    this.isSyncing.set(true);

    try {
      const ops = await workshopDb.syncOutbox.orderBy('clientTimestamp').toArray();
      if (!isSameWorkshopSession()) return;
      if (ops.length > 0) {
        const results = await firstValueFrom(
          this.http.post<PushResult[]>(`${this.apiBase}/push`, ops)
        );
        if (!isSameWorkshopSession()) return;
        for (const r of results) {
          if (!isSameWorkshopSession()) return;
          if (r.status === 'APPLIED' || r.status === 'ALREADY_APPLIED') {
            await workshopDb.syncOutbox.delete(r.operationId);
          } else {
            await workshopDb.syncOutbox.update(r.operationId, {
              status: 'ERROR',
              errorMessage: r.message ?? 'Erreur de synchronisation'
            });
          }
        }
      }

      if (!isSameWorkshopSession()) return;
      const pull = await firstValueFrom(this.http.get<PullResponse>(`${this.apiBase}/pull`));
      if (!isSameWorkshopSession()) return;
      await workshopDb.transaction('rw', workshopDb.customers, workshopDb.models, workshopDb.orders, workshopDb.appointments, workshopDb.measurements, async () => {
        if (!isSameWorkshopSession()) return;
        await workshopDb.customers.bulkPut(pull.customers);
        await workshopDb.models.bulkPut(pull.models);
        await workshopDb.orders.bulkPut(pull.orders);
        await workshopDb.appointments.bulkPut(pull.appointments);
        await workshopDb.measurements.bulkPut(pull.measurements);
      });
    } catch {
      // Conservation silencieuse en file locale sans perte de données
    } finally {
      await this.refreshCounts();
      this.isSyncing.set(false);
      if (this.isOnline()) {
        this.lastSyncAt.set(new Date().toISOString());
      }
    }
  }
}
