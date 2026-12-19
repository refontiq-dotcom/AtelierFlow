import { Component, OnInit, signal, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common';
import { OperationsService } from '../../core/services/operations.service';
import { Customer, Appointment, Order } from '../../core/models/operations.models';
import { SyncEngineService } from '../../core/services/sync-engine.service';
import { OfflineDbService } from '../../core/services/offline-db.service';

@Component({
  selector: 'app-calendar',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="page">
      <div class="page-header">
        <a routerLink="/" class="af-btn af-btn-outline">← Accueil</a>
        <h1>📅 Calendrier</h1>
        <button class="af-btn af-btn-primary" (click)="showForm.set(!showForm())">
          {{ showForm() ? 'Fermer' : '+ Nouveau rendez-vous' }}
        </button>
      </div>

      <!-- Statut de connexion -->
      <div class="sync-status" [class.syncing]="sync.isSyncing()" [class.online]="sync.isOnline()">
        <span class="sync-dot"></span>
        <span>
          @if (sync.isSyncing()) {
            🔄 Mise à jour en cours...
          } @else if (sync.isOnline()) {
            ✅ Connecté ({{ sync.pendingCount() }} en attente)
          } @else {
            📴 Sans Internet ({{ sync.pendingCount() }} en attente)
          }
        </span>
      </div>

      <!-- Alertes hors du formulaire : le message de confirmation reste
           visible après fermeture du panneau (notamment « Hors ligne »). -->
      @if (error()) { <div class="af-alert-error">{{ error() }}</div> }
      @if (success()) { <div class="af-alert-success">{{ success() }}</div> }

      @if (showForm()) {
        <form class="af-card form-card" (ngSubmit)="createAppointment()">
          <h2>Ajouter un rendez-vous</h2>
          <div class="grid-2">
            <div class="af-field">
              <label>Client *</label>
              <select name="customerId" [(ngModel)]="customerId" required>
                <option value="">-- Sélectionner un client --</option>
                @for (c of customers(); track c.id) {
                  <option [value]="c.id">{{ c.fullName }} ({{ c.phone }})</option>
                }
              </select>
            </div>
            <div class="af-field">
              <label>Date et heure *</label>
              <input name="scheduledAt" type="datetime-local" [(ngModel)]="scheduledAt" required />
            </div>
            <div class="af-field">
              <label>Objet du rendez-vous (facultatif)</label>
              <input name="title" [(ngModel)]="title" placeholder="Par défaut : Rendez-vous" />
            </div>
            <div class="af-field">
              <label>Commande liée (optionnel)</label>
              <select name="orderId" [(ngModel)]="orderId">
                <option value="">-- Aucune --</option>
                @for (o of orders(); track o.id) {
                  <option [value]="o.id">{{ o.orderNumber }} - {{ o.customerName }}</option>
                }
              </select>
            </div>
            <div class="af-field full-width">
              <label>Notes</label>
              <textarea name="notes" [(ngModel)]="notes" placeholder="Détails du rendez-vous..." rows="3"></textarea>
            </div>
          </div>
          <button type="submit" class="af-btn af-btn-primary" [disabled]="saving()">
            Enregistrer le rendez-vous
          </button>
        </form>
      }

      <div class="af-card search-bar">
        <input
          type="search"
          [(ngModel)]="searchQuery"
          (ngModelChange)="filterAppointments()"
          placeholder="🔍 Rechercher par client, titre..."
        />
      </div>

      <div class="calendar-view">
        @if (loading()) {
          <div class="loading">Chargement du calendrier...</div>
        } @else if (filteredAppointments().length === 0) {
          <div class="empty">Aucun rendez-vous. Appuyez sur « + Nouveau rendez-vous ».</div>
        } @else {
          <div class="appointments-list">
            @for (appt of filteredAppointments(); track appt.id) {
              <div class="af-card appointment-card" [class.past]="isPast(appt.scheduledAt)">
                <div class="appt-header">
                  <div class="appt-date">
                    <span class="day">{{ getDay(appt.scheduledAt) }}</span>
                    <span class="month">{{ getMonth(appt.scheduledAt) }}</span>
                  </div>
                  <div class="appt-info">
                    <div class="appt-title">{{ appt.title }}</div>
                    <div class="appt-meta">
                      <span>👤 {{ appt.customerName }}</span>
                      <span>🕐 {{ getTime(appt.scheduledAt) }}</span>
                      @if (appt.notes) {
                        <span class="appt-notes" [title]="appt.notes">{{ appt.notes }}</span>
                      }
                    </div>
                  </div>
                  <div class="appt-status" [ngClass]="appt.status">
                    {{ getStatusLabel(appt.status) }}
                  </div>
                </div>
                <div class="appt-actions">
                  <button
                    type="button"
                    class="appt-btn"
                    [class.active]="appt.status === 'COMPLETED'"
                    [disabled]="setStatus()"
                    (click)="setAppointmentStatus(appt, 'COMPLETED')">
                    ✅ Fait
                  </button>
                  <button
                    type="button"
                    class="appt-btn"
                    [class.active]="appt.status === 'CANCELLED'"
                    [disabled]="setStatus()"
                    (click)="setAppointmentStatus(appt, 'CANCELLED')">
                    ❌ Annulé
                  </button>
                  <button
                    type="button"
                    class="appt-btn"
                    [class.active]="appt.status === 'NO_SHOW'"
                    [disabled]="setStatus()"
                    (click)="setAppointmentStatus(appt, 'NO_SHOW')">
                    🚫 Absent
                  </button>
                </div>
              </div>
            }
          </div>
        }
      </div>
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.Eager,
  styles: [`
    .page { max-width: 1080px; margin: 0 auto; padding: 1rem; display: flex; flex-direction: column; gap: 1rem; }
    .page-header { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 0.75rem; h1 { margin: 0; color: var(--af-primary); } }
    .sync-status { display: flex; align-items: center; gap: 0.5rem; padding: 0.5rem 0.75rem; border-radius: 8px; font-size: 0.85rem; background: var(--af-surface); border: 1px solid var(--af-border); }
    .sync-dot { width: 8px; height: 8px; border-radius: 50%; background: var(--af-text-muted); display: inline-block; }
    .sync-status.online .sync-dot { background: #2D6A4F; }
    .sync-status.syncing .sync-dot { background: #E07A22; animation: pulse 1s infinite; }
    @keyframes pulse { 0%, 100% { opacity: 1; } 50% { opacity: 0.5; } }
    .form-card h2 { color: var(--af-primary); margin: 0 0 0.75rem; }
    .grid-2 { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 0.75rem; margin-bottom: 1rem; }
    .full-width { grid-column: 1 / -1; }
    .search-bar input { width: 100%; min-height: 48px; border: 1.5px solid var(--af-border); border-radius: 10px; padding: 0.65rem 1rem; font-size: 1rem; }
    .appointments-list { display: flex; flex-direction: column; gap: 0.75rem; }
    .appointment-card { display: flex; align-items: center; gap: 1rem; padding: 1rem; transition: transform 0.15s; }
    .appointment-card:hover { transform: translateX(4px); }
    .appointment-card.past { opacity: 0.6; }
    .appt-header { display: flex; align-items: center; gap: 1rem; flex: 1; min-width: 0; }
    .appt-actions { display: flex; gap: 0.35rem; flex-shrink: 0; flex-wrap: wrap; }
    .appt-btn {
      border: 1.5px solid var(--af-border);
      background: var(--af-surface);
      color: var(--af-text-muted);
      border-radius: 6px;
      padding: 0.3rem 0.55rem;
      font-size: 0.72rem;
      font-weight: 600;
      cursor: pointer;
      transition: border-color 0.15s, background 0.15s;
      &:hover:not(:disabled) { border-color: var(--af-primary); }
      &:disabled { opacity: 0.5; cursor: default; }
      &.active { background: var(--af-primary); border-color: var(--af-primary); color: #fff; }
    }
    .appt-date { display: flex; flex-direction: column; align-items: center; min-width: 60px; background: var(--af-primary); color: white; border-radius: 10px; padding: 0.5rem; flex-shrink: 0; }
    .appt-date .day { font-size: 1.5rem; font-weight: 700; line-height: 1; }
    .appt-date .month { font-size: 0.7rem; text-transform: uppercase; opacity: 0.9; }
    .appt-info { flex: 1; min-width: 0; }
    .appt-title { font-weight: 700; font-size: 1.05rem; color: var(--af-primary); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
    .appt-meta { display: flex; flex-wrap: wrap; gap: 0.75rem; margin-top: 0.35rem; font-size: 0.85rem; color: var(--af-text-muted); }
    .appt-notes { background: var(--af-surface); padding: 0.15rem 0.5rem; border-radius: 4px; max-width: 200px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
    .appt-status { font-size: 0.7rem; font-weight: 600; padding: 0.25rem 0.5rem; border-radius: 4px; text-transform: uppercase; flex-shrink: 0; }
    .appt-status.SCHEDULED { background: #E8F4FD; color: #1A73E8; }
    .appt-status.COMPLETED { background: #E8F5E9; color: #2E7D32; }
    .appt-status.CANCELLED { background: #FDEDEC; color: #C1121F; }
    .appt-status.NO_SHOW { background: #FFF3E0; color: #E07A22; }
    .empty, .loading { text-align: center; color: var(--af-text-muted); padding: 2rem; }
  `]
})
export class CalendarComponent implements OnInit {
  appointments = signal<Appointment[]>([]);
  filteredAppointments = signal<Appointment[]>([]);
  customers = signal<Customer[]>([]);
  orders = signal<Order[]>([]);

  showForm = signal(false);
  loading = signal(true);
  saving = signal(false);
  setStatus = signal(false);
  error = signal<string | null>(null);
  success = signal<string | null>(null);
  searchQuery = '';

  // Champs du formulaire
  customerId = '';
  scheduledAt = '';
  title = 'Rendez-vous';
  orderId = '';
  notes = '';

  constructor(
    private readonly ops: OperationsService,
    private readonly route: ActivatedRoute,
    public readonly sync: SyncEngineService,
    private readonly offlineDb: OfflineDbService
  ) {}

  ngOnInit(): void {
    const customerId = this.route.snapshot.queryParamMap.get('customerId');
    const orderId = this.route.snapshot.queryParamMap.get('orderId');
    if (customerId) {
      this.customerId = customerId;
      this.showForm.set(true);
    }
    if (orderId) {
      this.orderId = orderId;
      this.title = 'Essayage';
    }
    void this.loadData();
  }

  /** Affiche d'abord le cache local, puis actualise les clients et commandes depuis l'API. */
  private async loadData(): Promise<void> {
    this.loading.set(true);
    try {
      const [customers, localAppointments, localOrders] = await Promise.all([
        this.offlineDb.db.customers.toArray(),
        this.offlineDb.db.appointments.toArray(),
        this.offlineDb.db.orders.toArray()
      ]);
      this.customers.set(customers);
      this.orders.set(localOrders);

      // Actualise les clients et commandes depuis le serveur ; le cache reste disponible hors ligne.
      this.ops.searchCustomers().subscribe({
        next: (list) => {
          this.customers.set(list);
          void this.offlineDb.db.customers.bulkPut(list).catch(() => {});
        },
        error: () => {}
      });
      this.ops.listOrders().subscribe({
        next: (list) => {
          this.orders.set(list);
          void this.offlineDb.db.orders.bulkPut(list).catch(() => {});
        },
        error: () => {}
      });

      if (localAppointments.length > 0) {
        this.appointments.set(localAppointments);
      } else {
        // Premier lancement : le cache local est vide, on tente le serveur
        this.ops.listAppointments().subscribe({
          next: (list) => {
            this.appointments.set(list);
            void this.offlineDb.db.appointments.bulkPut(list);
            this.filterAppointments();
          }
        });
      }
      this.filterAppointments();
    } catch {
      // Bascule API si IndexedDB n'est pas dispo
      this.ops.searchCustomers().subscribe({
        next: (list) => {
          this.customers.set(list);
        },
        error: () => {}
      });
      this.ops.listOrders().subscribe({
        next: (list) => this.orders.set(list),
        error: () => {}
      });
      this.ops.listAppointments().subscribe({
        next: (list) => {
          this.appointments.set(list);
          this.filterAppointments();
        }
      });
    } finally {
      this.loading.set(false);
    }
  }

  filterAppointments(): void {
    const query = this.searchQuery.toLowerCase().trim();
    const filtered = this.appointments().filter((appt) =>
      !query ||
      appt.customerName.toLowerCase().includes(query) ||
      appt.title.toLowerCase().includes(query) ||
      (appt.notes?.toLowerCase().includes(query) ?? false)
    );
    // Tri : prochains d'abord
    filtered.sort((a, b) => new Date(a.scheduledAt).getTime() - new Date(b.scheduledAt).getTime());
    this.filteredAppointments.set(filtered);
  }

  createAppointment(): void {
    this.error.set(null);
    this.success.set(null);

    if (!this.customerId || !this.scheduledAt) {
      this.error.set('Choisissez un client et une date pour le rendez-vous.');
      return;
    }

    const payload = {
      customerId: this.customerId,
      scheduledAt: new Date(this.scheduledAt).toISOString(),
      title: this.title.trim() || 'Rendez-vous',
      orderId: this.orderId || undefined,
      notes: this.notes?.trim() || undefined
    };
    const operationId = crypto.randomUUID();
    const clientTimestamp = new Date().toISOString();

    this.saving.set(true);
    this.ops.createAppointment(payload).subscribe({
      next: (appt) => {
        // Écriture locale immédiate pour l'UI offline
        void this.offlineDb.db.appointments.put({ ...appt, createdAt: clientTimestamp, updatedAt: clientTimestamp });
        this.appointments.update((list) => [...list, { ...appt, createdAt: clientTimestamp, updatedAt: clientTimestamp }]);
        this.filterAppointments();

        this.success.set('Rendez-vous enregistré ✅');
        this.resetForm();
        this.showForm.set(false);
        this.saving.set(false);
      },
      error: (err) => {
        // Hors ligne ou erreur : on range la mutation dans l'outbox (pattern outbox)
        void this.offlineDb.enqueue({
          operationId,
          entityType: 'APPOINTMENT',
          entityId: operationId,
          action: 'CREATE',
          clientTimestamp,
          payload
        });
        // Affichage local immédiat malgré l'échec réseau
        const localAppt: Appointment = {
          id: operationId,
          customerId: this.customerId,
          customerName: this.customers().find((c) => c.id === this.customerId)?.fullName ?? 'Client',
          title: payload.title,
          scheduledAt: payload.scheduledAt,
          status: 'SCHEDULED',
          notes: payload.notes ?? undefined,
          createdAt: clientTimestamp,
          updatedAt: clientTimestamp
        };
        void this.offlineDb.db.appointments.put(localAppt);
        this.appointments.update((list) => [...list, localAppt]);
        this.filterAppointments();

        this.success.set('📴 Sans Internet — rendez-vous enregistré, il sera transmis plus tard');
        this.resetForm();
        this.showForm.set(false);
        this.saving.set(false);
      }
    });
  }

  /** Passe un rendez-vous à un nouvel état (« Fait », « Annulé », « Absent »).
      En ligne : envoyé au serveur. Hors ligne : rangé pour plus tard + affichage local immédiat. */
  setAppointmentStatus(appt: Appointment, newStatus: string): void {
    this.error.set(null);
    this.success.set(null);
    if (appt.status === newStatus) return;

    const label = this.getStatusLabel(newStatus);
    const payload = { status: newStatus };

    const applyLocally = () => {
      const updated: Appointment = { ...appt, status: newStatus };
      this.appointments.update((list) => list.map((a) => (a.id === appt.id ? updated : a)));
      void this.offlineDb.db.appointments.put(updated);
      this.filterAppointments();
      this.success.set(`Rendez-vous marqué « ${label} » ✅`);
    };

    this.setStatus.set(true);
    this.ops.updateAppointmentStatus(appt.id, newStatus).subscribe({
      next: () => {
        applyLocally();
        this.setStatus.set(false);
      },
      error: () => {
        // Hors ligne ou erreur : on range la demande pour plus tard (même numéro que le rendez-vous)
        void this.offlineDb.enqueue({
          operationId: crypto.randomUUID(),
          entityType: 'APPOINTMENT',
          entityId: appt.id,
          action: 'UPDATE_STATUS',
          clientTimestamp: new Date().toISOString(),
          payload
        });
        applyLocally();
        this.success.set('📴 Sans Internet — changement enregistré, il sera transmis plus tard');
        this.setStatus.set(false);
      }
    });
  }

  private resetForm(): void {
    this.customerId = '';
    this.scheduledAt = '';
    this.title = 'Rendez-vous';
    this.orderId = '';
    this.notes = '';
  }

  isPast(dateStr: string): boolean {
    return new Date(dateStr).getTime() < Date.now();
  }

  getDay(dateStr: string): string {
    return new Date(dateStr).getDate().toString().padStart(2, '0');
  }

  getMonth(dateStr: string): string {
    return new Date(dateStr).toLocaleDateString('fr-FR', { month: 'short' }).toUpperCase();
  }

  getTime(dateStr: string): string {
    return new Date(dateStr).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' });
  }

  getStatusLabel(status: string): string {
    const labels: Record<string, string> = {
      SCHEDULED: 'Planifié',
      COMPLETED: 'Terminé',
      CANCELLED: 'Annulé',
      NO_SHOW: 'Absent'
    };
    return labels[status] ?? status;
  }
}
