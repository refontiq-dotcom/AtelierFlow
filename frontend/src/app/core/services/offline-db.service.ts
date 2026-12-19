import { Injectable } from '@angular/core';
import Dexie, { Table } from 'dexie';
import { Appointment, ClothingModel, Customer, MeasurementProfile, Order } from '../models/operations.models';

export interface OutboxOperation {
  operationId: string;
  entityType: 'CUSTOMER' | 'ORDER' | 'PAYMENT' | 'APPOINTMENT' | 'MEASUREMENT' | 'MODEL';
  entityId: string;
  action: 'CREATE' | 'UPDATE' | 'UPDATE_STATUS';
  clientTimestamp: string;
  payload: unknown;
  status: 'PENDING' | 'ERROR';
  errorMessage?: string;
}

class AtelierFlowDexie extends Dexie {
  customers!: Table<Customer, string>;
  models!: Table<ClothingModel, string>;
  orders!: Table<Order, string>;
  appointments!: Table<Appointment, string>;
  measurements!: Table<MeasurementProfile, string>;
  syncOutbox!: Table<OutboxOperation, string>;

  constructor(databaseName: string) {
    super(databaseName);
    this.version(1).stores({
      customers: 'id, fullName, phone',
      models: 'id, name, category',
      orders: 'id, orderNumber, customerId, status, dueDate',
      appointments: 'id, customerId, scheduledAt, status',
      measurements: 'id, customerId, garmentType, takenAt',
      syncOutbox: 'operationId, entityType, status, clientTimestamp'
    });
  }
}

@Injectable({ providedIn: 'root' })
export class OfflineDbService {
  private activeWorkshopId: string | null = null;
  db = new AtelierFlowDexie('AtelierFlowOfflineDB_guest');

  /** Chaque atelier possède sa base locale. La déconnexion ne détruit aucune donnée. */
  switchWorkshop(workshopId: string | null): void {
    const normalizedId = workshopId?.trim() || null;
    if (normalizedId === this.activeWorkshopId) return;

    this.db.close();
    this.activeWorkshopId = normalizedId;
    const databaseName = normalizedId
      ? `AtelierFlowOfflineDB_${encodeURIComponent(normalizedId)}`
      : 'AtelierFlowOfflineDB_guest';
    this.db = new AtelierFlowDexie(databaseName);
  }

  async enqueue(op: Omit<OutboxOperation, 'status'>): Promise<void> {
    await this.db.syncOutbox.put({ ...op, status: 'PENDING' });
  }

  async pendingOperations(): Promise<OutboxOperation[]> {
    return this.db.syncOutbox.orderBy('clientTimestamp').toArray();
  }

  async countPending(): Promise<number> {
    return this.db.syncOutbox.count();
  }

  /** Exporte les données de l'atelier actif vers JSON. */
  async exportAll(): Promise<string> {
    const [customers, models, orders, appointments, measurements, outbox] = await Promise.all([
      this.db.customers.toArray(),
      this.db.models.toArray(),
      this.db.orders.toArray(),
      this.db.appointments.toArray(),
      this.db.measurements.toArray(),
      this.db.syncOutbox.toArray()
    ]);
    return JSON.stringify({
      exportedAt: new Date().toISOString(),
      version: 1,
      customers,
      models,
      orders,
      appointments,
      measurements,
      syncOutbox: outbox
    }, null, 2);
  }

  /** Importe une sauvegarde dans la base de l'atelier actif. */
  async importAll(data: any): Promise<void> {
    if (!data || data.version !== 1) {
      throw new Error('Format de sauvegarde invalide ou version non supportée');
    }
    await this.db.transaction('rw', this.db.customers, this.db.models, this.db.orders, this.db.appointments, this.db.measurements, async () => {
      if (data.customers?.length) await this.db.customers.bulkPut(data.customers);
      if (data.models?.length) await this.db.models.bulkPut(data.models);
      if (data.orders?.length) await this.db.orders.bulkPut(data.orders);
      if (data.appointments?.length) await this.db.appointments.bulkPut(data.appointments);
      if (data.measurements?.length) await this.db.measurements.bulkPut(data.measurements);
    });
    if (data.syncOutbox?.length) await this.db.syncOutbox.bulkPut(data.syncOutbox);
  }

  /** Suppression explicite uniquement ; ne pas appeler automatiquement à la déconnexion. */
  async clearAll(): Promise<void> {
    await this.db.transaction('rw', this.db.customers, this.db.models, this.db.orders, this.db.appointments, this.db.measurements, async () => {
      await Promise.all([
        this.db.customers.clear(),
        this.db.models.clear(),
        this.db.orders.clear(),
        this.db.appointments.clear(),
        this.db.measurements.clear()
      ]);
    });
    await this.db.syncOutbox.clear();
  }
}
