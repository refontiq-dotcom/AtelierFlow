import { Component, OnInit, signal, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import {
  Customer,
  ORDER_STATUS_LABELS,
  Order,
  OrderStatus,
  PaymentMethod
} from '../../core/models/operations.models';
import { OperationsService } from '../../core/services/operations.service';
import { PhotoUploadService } from '../../core/services/photo-upload.service';

@Component({
  selector: 'app-orders',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="page">
      <div class="page-header">
        <a routerLink="/" class="af-btn af-btn-outline">← Accueil</a>
        <h1>🧵 Commandes & Paiements</h1>
        <button class="af-btn af-btn-primary" (click)="showForm.set(!showForm()); createdOrder.set(false)">
          {{ showForm() ? 'Fermer' : '+ Nouvelle commande' }}
        </button>
      </div>

      @if (createdOrder() && !showForm()) {
        <section class="af-card order-success">
          <h2>Commande enregistrée</h2>
          <p>La commande est ajoutée à votre atelier. Vous pouvez maintenant programmer un essayage ou suivre la confection.</p>
          <div class="success-actions">
            <a class="af-btn af-btn-primary" [routerLink]="['/calendar']" [queryParams]="{ customerId: createdOrderContext()?.customerId, orderId: createdOrderContext()?.orderId }">Planifier un essayage</a>
            <button type="button" class="af-btn af-btn-outline" (click)="createdOrderContext.set(null); createdOrder.set(false)">Continuer</button>
          </div>
        </section>
      }

      @if (showForm()) {
        <form class="af-card" (ngSubmit)="createOrder()">
          <h2>Nouvelle commande</h2>
          @if (error()) { <div class="af-alert-error">{{ error() }}</div> }
          <div class="grid-2">
            <div class="af-field">
              <label>Client *</label>
              <select name="customerId" [(ngModel)]="customerId" required>
                <option value="">-- Choisir un client --</option>
                @for (c of customers(); track c.id) {
                  <option [value]="c.id">{{ c.fullName }} ({{ c.phone }})</option>
                }
              </select>
            </div>
            <div class="af-field">
              <label>Vêtement à confectionner</label>
              <input name="garmentLabel" [(ngModel)]="garmentLabel" placeholder="Par défaut : Tenue sur mesure" />
              <small class="field-hint">Vous pourrez préciser le modèle plus tard.</small>
            </div>
            <div class="af-field">
              <label>Prix convenu (FCFA) — facultatif</label>
              <input type="number" name="agreedPrice" [(ngModel)]="agreedPrice" min="0" placeholder="À définir plus tard" />
            </div>
            <div class="af-field">
              <label>Acompte reçu (FCFA) — facultatif</label>
              <input type="number" name="initialDeposit" [(ngModel)]="initialDeposit" min="0" placeholder="0" />
            </div>
            <div class="af-field">
              <label>Moyen de paiement</label>
              <select name="depositMethod" [(ngModel)]="depositMethod">
                <option value="CASH">Espèces</option>
                <option value="MOBILE_MONEY">Mobile Money</option>
                <option value="TRANSFER">Virement</option>
                <option value="OTHER">Autre</option>
              </select>
            </div>
            <div class="af-field">
              <label>Date de livraison prévue</label>
              <input type="date" name="dueDate" [(ngModel)]="dueDate" />
            </div>
            <div class="af-field photo-field">
              <label>Photo de référence</label>
              <div class="photo-row">
                @if (photoDataUrl()) {
                  <img [src]="photoDataUrl()" alt="Aperçu photo" class="photo-preview" />
                  <button type="button" class="af-btn af-btn-outline" (click)="photoDataUrl.set(null)">✕ Retirer</button>
                } @else {
                  <button type="button" class="af-btn af-btn-outline" [disabled]="uploadingPhoto()" (click)="pickPhoto()">
                    {{ uploadingPhoto() ? '⏳ Envoi de la photo...' : '📷 Prendre une photo' }}
                  </button>
                }
              </div>
            </div>
          </div>
          <button type="submit" class="af-btn af-btn-primary" [disabled]="uploadingPhoto()">Enregistrer la commande</button>
        </form>
      }

      <div class="orders-list">
        @for (o of orders(); track o.id) {
          <div class="af-card order-card">
            @if (o.referencePhotoUrl) {
              <img
                [src]="photoService.fullFileUrl(o.referencePhotoUrl)"
                alt="Photo de référence"
                class="order-photo"
              />
            }
            <div class="order-top">
              <div>
                <span class="order-num">{{ o.orderNumber }}</span>
                <h3>{{ o.customerName }} · {{ o.customerPhone }}</h3>
              </div>
              <span class="status-pill" [style.background]="statusInfo(o.status).color">
                {{ statusInfo(o.status).label }}
              </span>
            </div>

            <div class="amounts">
              <div>Prix : <strong>{{ o.agreedPrice }} FCFA</strong></div>
              <div class="paid">Payé : <strong>{{ o.totalPaid }} FCFA</strong></div>
              <div class="rest" [class.zero]="o.remainingBalance === 0">
                Reste : <strong>{{ o.remainingBalance }} FCFA</strong>
              </div>
            </div>

            @if (o.dueDate) {
              <div class="due">📅 Livraison prévue : {{ o.dueDate }}</div>
            }

            <div class="order-actions">
              <select [ngModel]="o.status" (ngModelChange)="changeStatus(o.id, $event)" class="status-select">
                @for (s of allStatuses; track s) {
                  <option [value]="s">{{ statusInfo(s).label }}</option>
                }
              </select>

              @if (o.remainingBalance > 0) {
                <button class="af-btn af-btn-primary" (click)="openPayment(o)">
                  💰 Encaisser un paiement
                </button>
              }
            </div>

            @if (payingOrderId() === o.id) {
              <form class="pay-box" (ngSubmit)="submitPayment(o.id)">
                <input type="number" name="payAmount" [(ngModel)]="payAmount" [max]="o.remainingBalance" min="1" placeholder="Montant FCFA" required />
                <select name="payMethod" [(ngModel)]="payMethod">
                  <option value="CASH">Espèces</option>
                  <option value="MOBILE_MONEY">Mobile Money</option>
                  <option value="TRANSFER">Virement</option>
                  <option value="OTHER">Autre</option>
                </select>
                <button type="submit" class="af-btn af-btn-primary">Valider</button>
              </form>
            }
          </div>
        } @empty {
          <div class="af-card empty">Aucune commande enregistrée.</div>
        }
      </div>
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.Eager,
  styles: [`
    .page { max-width: 1080px; margin: 0 auto; padding: 1rem; display: flex; flex-direction: column; gap: 1rem; }
    .page-header { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 0.75rem; h1 { margin: 0; color: var(--af-primary); } }
    .grid-2 { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 0.75rem; }
    .photo-field { grid-column: 1 / -1; }
    .photo-row { display: flex; align-items: center; gap: 0.75rem; }
    .photo-preview { width: 72px; height: 72px; object-fit: cover; border-radius: 10px; border: 2px solid var(--af-border); }
    .order-photo { width: 100%; height: 170px; object-fit: cover; border-radius: 10px; margin-bottom: 0.75rem; }
    .orders-list { display: flex; flex-direction: column; gap: 1rem; }
    .order-top { display: flex; justify-content: space-between; align-items: flex-start; gap: 0.75rem; flex-wrap: wrap; h3 { margin: 0.25rem 0 0; } }
    .order-num { font-weight: 800; color: var(--af-primary); font-size: 0.95rem; }
    .status-pill { color: #fff; padding: 0.35rem 0.75rem; border-radius: 999px; font-weight: 700; font-size: 0.85rem; }
    .amounts { display: flex; flex-wrap: wrap; gap: 1rem; margin: 0.75rem 0; font-size: 1rem; }
    .paid { color: var(--af-success); }
    .rest { color: var(--af-warning); &.zero { color: var(--af-success); } }
    .due { color: var(--af-text-muted); font-size: 0.92rem; margin-bottom: 0.75rem; }
    .field-hint { color:var(--af-text-muted); font-size:.82rem; }
    .order-success h2 { margin:0 0 .35rem; color:var(--af-primary); }
    .order-success p { color:var(--af-text-muted); }
    .success-actions { display:flex; flex-wrap:wrap; gap:.6rem; }
    .order-actions { display: flex; flex-wrap: wrap; gap: 0.65rem; align-items: center; }
    .status-select { min-height: 48px; border: 1.5px solid var(--af-border); border-radius: 10px; padding: 0.5rem 0.75rem; font-size: 0.95rem; font-weight: 600; }
    .pay-box {
      margin-top: 0.75rem; padding-top: 0.75rem; border-top: 1px solid var(--af-border);
      display: flex; flex-wrap: wrap; gap: 0.5rem;
      input, select { min-height: 46px; border: 1.5px solid var(--af-border); border-radius: 10px; padding: 0.45rem 0.75rem; }
    }
    .empty { text-align: center; color: var(--af-text-muted); padding: 2rem; }
  `]
})
export class OrdersComponent implements OnInit {
  orders = signal<Order[]>([]);
  customers = signal<Customer[]>([]);
  showForm = signal(false);
  createdOrder = signal(false);
  error = signal<string | null>(null);
  createdOrderContext = signal<{ customerId: string; orderId: string } | null>(null);
  payingOrderId = signal<string | null>(null);

  allStatuses = Object.keys(ORDER_STATUS_LABELS) as OrderStatus[];

  customerId = '';
  garmentLabel = '';
  agreedPrice: number | null = 0;
  initialDeposit: number | null = 0;
  depositMethod: PaymentMethod = 'CASH';
  dueDate = '';

  payAmount = 0;
  payMethod: PaymentMethod = 'CASH';

  /** Photo de référence (dataURL) uploadée avant la création de la commande. */
  photoDataUrl = signal<string | null>(null);
  uploadingPhoto = signal(false);

  constructor(
    private readonly ops: OperationsService,
    public readonly photoService: PhotoUploadService,
    private readonly route: ActivatedRoute
  ) {}

  ngOnInit(): void {
    const custFilter = this.route.snapshot.queryParamMap.get('customerId') ?? undefined;
    if (custFilter) {
      this.customerId = custFilter;
      this.showForm.set(true);
    }
    this.ops.searchCustomers().subscribe((list) => this.customers.set(list));
    this.loadOrders(custFilter);
  }

  loadOrders(customerId?: string): void {
    this.ops.listOrders(undefined, customerId).subscribe((list) => this.orders.set(list));
  }

  statusInfo(status: OrderStatus) {
    return ORDER_STATUS_LABELS[status];
  }

  async pickPhoto(): Promise<void> {
    this.uploadingPhoto.set(true);
    try {
      const img = await this.photoService.pickImage('camera');
      if (img?.dataUrl) this.photoDataUrl.set(img.dataUrl);
    } finally {
      this.uploadingPhoto.set(false);
    }
  }

  async createOrder(): Promise<void> {
    this.error.set(null);
    if (!this.customerId) return;
    if ((this.initialDeposit ?? 0) > (this.agreedPrice ?? 0)) {
      this.error.set('Renseignez un prix convenu au moins égal à l’acompte reçu.');
      return;
    }
    const photo = this.photoDataUrl();

    // Pas de PATCH /orders générique côté backend : la photo de référence
    // part dans la demande de création. On l'upload d'abord (sans entityId),
    // puis on renvoie referencePhotoUrl.
    let referencePhotoUrl: string | undefined;
    if (photo) {
      this.uploadingPhoto.set(true);
      try {
        const up = await this.photoService.upload(
          { dataUrl: photo },
          'ORDER',
          undefined,
          `ref-${Date.now()}.jpg`
        );
        referencePhotoUrl = up.url;
      } catch {
        // Réseau indisponible : on crée la commande sans photo
      } finally {
        this.uploadingPhoto.set(false);
      }
    }

    this.ops
      .createOrder({
        customerId: this.customerId,
        agreedPrice: this.agreedPrice ?? 0,
        initialDeposit: this.initialDeposit ?? 0,
        depositMethod: this.depositMethod,
        dueDate: this.dueDate || undefined,
        referencePhotoUrl,
        items: [{ garmentLabel: this.garmentLabel.trim() || 'Tenue sur mesure', quantity: 1, unitPrice: this.agreedPrice ?? 0 }]
      })
      .subscribe({
        next: (order) => {
        this.createdOrderContext.set({ customerId: order.customerId, orderId: order.id });
        this.customerId = '';
        this.garmentLabel = '';
        this.agreedPrice = 0;
        this.initialDeposit = 0;
        this.dueDate = '';
        this.photoDataUrl.set(null);
        this.showForm.set(false);
        this.createdOrder.set(true);
        this.loadOrders();
        },
        error: (err) => this.error.set(err?.error?.error ?? 'Impossible d’enregistrer la commande. Vérifiez les informations.')
      });
  }

  changeStatus(orderId: string, status: OrderStatus): void {
    this.ops.updateOrderStatus(orderId, status).subscribe(() => this.loadOrders());
  }

  openPayment(order: Order): void {
    this.payingOrderId.set(this.payingOrderId() === order.id ? null : order.id);
    this.payAmount = order.remainingBalance;
  }

  submitPayment(orderId: string): void {
    this.ops.recordPayment(orderId, {
      amount: this.payAmount,
      paymentMethod: this.payMethod
    }).subscribe(() => {
      this.payingOrderId.set(null);
      this.loadOrders();
    });
  }
}
