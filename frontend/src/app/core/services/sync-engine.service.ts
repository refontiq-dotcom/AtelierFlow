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
    this.isSyncing.set(true);

    try {
      const ops = await this.offlineDb.pendingOperations();
      if (!this.auth.isAuthenticated()) return;
      if (ops.length > 0) {
        const results = await firstValueFrom(
          this.http.post<PushResult[]>(`${this.apiBase}/push`, ops)
        );
        if (!this.auth.isAuthenticated()) return;
        for (const r of results) {
          if (r.status === 'APPLIED' || r.status === 'ALREADY_APPLIED') {
            await this.offlineDb.db.syncOutbox.delete(r.operationId);
          } else {
            await this.offlineDb.db.syncOutbox.update(r.operationId, {
              status: 'ERROR',
              errorMessage: r.message ?? 'Erreur de synchronisation'
            });
          }
        }
      }

      if (!this.auth.isAuthenticated()) return;
      const pull = await firstValueFrom(this.http.get<PullResponse>(`${this.apiBase}/pull`));
      if (!this.auth.isAuthenticated()) return;
      await this.offlineDb.db.transaction('rw', this.offlineDb.db.customers, this.offlineDb.db.models, this.offlineDb.db.orders, this.offlineDb.db.appointments, this.offlineDb.db.measurements, async () => {
        await this.offlineDb.db.customers.bulkPut(pull.customers);
        await this.offlineDb.db.models.bulkPut(pull.models);
        await this.offlineDb.db.orders.bulkPut(pull.orders);
        await this.offlineDb.db.appointments.bulkPut(pull.appointments);
        await this.offlineDb.db.measurements.bulkPut(pull.measurements);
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
