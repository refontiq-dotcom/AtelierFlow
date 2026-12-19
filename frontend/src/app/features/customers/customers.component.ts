import { Component, OnInit, signal, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Customer } from '../../core/models/operations.models';
import { OperationsService } from '../../core/services/operations.service';
import { PhotoUploadService } from '../../core/services/photo-upload.service';

@Component({
  selector: 'app-customers',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="page">
      <div class="page-header">
        <a routerLink="/" class="af-btn af-btn-outline">← Accueil</a>
        <h1>👤 Clients</h1>
        <button class="af-btn af-btn-primary" (click)="showForm.set(!showForm())">
          {{ showForm() ? 'Fermer' : '+ Nouveau client' }}
        </button>
      </div>

      @if (createdCustomerId() && !showForm()) {
        <section class="af-card next-step-card">
          <h2>Client enregistré</h2>
          <p>Votre fiche est créée. Vous pouvez prendre ses mesures maintenant ou passer directement à sa commande.</p>
          <div class="next-actions">
            <a class="af-btn af-btn-primary" [routerLink]="['/measurements']" [queryParams]="{ customerId: createdCustomerId() }">Prendre ses mesures</a>
            <a class="af-btn af-btn-outline" [routerLink]="['/orders']" [queryParams]="{ customerId: createdCustomerId() }">Créer une commande</a>
            <button type="button" class="text-action" (click)="createdCustomerId.set(null)">Continuer plus tard</button>
          </div>
        </section>
      }

      @if (showForm()) {
        <form class="af-card form-card" (ngSubmit)="createCustomer()">
          <h2>Ajouter un client</h2>
          <p class="form-hint">Le nom et le téléphone suffisent pour commencer. L’adresse, les observations et la photo pourront être ajoutées plus tard.</p>
          @if (error()) { <div class="af-alert-error">{{ error() }}</div> }
          <div class="grid-2">
            <div class="af-field">
              <label>Nom et prénom *</label>
              <input name="fullName" [(ngModel)]="fullName" placeholder="Ex: Awa Traoré" required />
            </div>
            <div class="af-field">
              <label>Téléphone *</label>
              <input name="phone" [(ngModel)]="phone" placeholder="Ex: +22501020304" required />
            </div>
            <div class="af-field">
              <label>Quartier / Adresse</label>
              <input name="address" [(ngModel)]="neighborhoodAddress" placeholder="Ex: Yopougon Maroc" />
            </div>
            <div class="af-field">
              <label>Observations</label>
              <input name="notes" [(ngModel)]="notes" placeholder="Ex: Aime les coupes amples" />
            </div>
            <div class="af-field photo-field">
              <label>Photo du client</label>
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
          <button type="submit" class="af-btn af-btn-primary" [disabled]="uploadingPhoto()">Enregistrer le client</button>
        </form>
      }

      <div class="af-card search-bar">
        <input
          type="search"
          [(ngModel)]="searchQuery"
          (ngModelChange)="loadCustomers()"
          placeholder="🔍 Rechercher par nom ou téléphone..."
        />
      </div>

      <div class="list-grid">
        @for (c of customers(); track c.id) {
          <div class="af-card customer-card">
            @if (c.photoUrl) {
              <img [src]="photoService.fullFileUrl(c.photoUrl)" alt="{{ c.fullName }}" class="customer-photo" />
            }
            <div class="cust-name">{{ c.fullName }}</div>
            <div class="cust-phone">📞 {{ c.phone }}</div>
            @if (c.neighborhoodAddress) {
              <div class="cust-sub">📍 {{ c.neighborhoodAddress }}</div>
            }
            <div class="cust-actions">
              <a [routerLink]="['/measurements']" [queryParams]="{ customerId: c.id }" class="af-btn af-btn-outline">
                📏 Mesures
              </a>
              <a [routerLink]="['/orders']" [queryParams]="{ customerId: c.id }" class="af-btn af-btn-primary">
                🧵 Commandes
              </a>
            </div>
          </div>
        } @empty {
          <div class="af-card empty">Aucun client trouvé. Appuyez sur « + Nouveau client ».</div>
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
    .customer-photo { width: 64px; height: 64px; object-fit: cover; border-radius: 12px; border: 2px solid var(--af-border); margin-bottom: 0.5rem; }
    .search-bar input { width: 100%; min-height: 48px; border: 1.5px solid var(--af-border); border-radius: 10px; padding: 0.65rem 1rem; font-size: 1rem; }
    .list-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 1rem; }
    .customer-card { display: flex; flex-direction: column; gap: 0.4rem; }
    .cust-name { font-size: 1.15rem; font-weight: 700; color: var(--af-primary); }
    .cust-phone { font-weight: 600; }
    .cust-sub { color: var(--af-text-muted); font-size: 0.9rem; }
    .cust-actions { display: flex; gap: 0.5rem; margin-top: 0.5rem; a { flex: 1; } }
    .empty { text-align: center; color: var(--af-text-muted); padding: 2rem; }
    .form-hint { margin:0 0 1rem; color:var(--af-text-muted); font-size:.9rem; }
    .next-step-card h2 { margin:0 0 .35rem; color:var(--af-primary); }
    .next-step-card p { margin:.25rem 0 1rem; color:var(--af-text-muted); }
    .next-actions { display:flex; flex-wrap:wrap; align-items:center; gap:.6rem; }
    .text-action { border:0; background:transparent; color:var(--af-primary); font:inherit; text-decoration:underline; cursor:pointer; padding:.5rem; }
  `]
})
export class CustomersComponent implements OnInit {
  customers = signal<Customer[]>([]);
  showForm = signal(false);
  createdCustomerId = signal<string | null>(null);
  error = signal<string | null>(null);
  searchQuery = '';

  fullName = '';
  phone = '';
  neighborhoodAddress = '';
  notes = '';

  /** Photo choisie (dataURL) en attente d'upload après création du client. */
  photoDataUrl = signal<string | null>(null);
  uploadingPhoto = signal(false);

  constructor(
    private readonly ops: OperationsService,
    public readonly photoService: PhotoUploadService
  ) {}

  ngOnInit(): void {
    this.loadCustomers();
  }

  loadCustomers(): void {
    this.ops.searchCustomers(this.searchQuery).subscribe({
      next: (list) => this.customers.set(list),
      error: () => {}
    });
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

  createCustomer(): void {
    this.error.set(null);
    this.ops.createCustomer({
      fullName: this.fullName,
      phone: this.phone,
      neighborhoodAddress: this.neighborhoodAddress || undefined,
      notes: this.notes || undefined
    }).subscribe({
      next: (customer) => {
        const photo = this.photoDataUrl();
        this.fullName = '';
        this.phone = '';
        this.neighborhoodAddress = '';
        this.notes = '';
        this.photoDataUrl.set(null);
        this.showForm.set(false);
        this.createdCustomerId.set(customer.id);
        this.loadCustomers();

        // Upload de la photo (si réseau) puis rattachement au client ; sinon conservée pour plus tard
        if (photo) {
          this.uploadingPhoto.set(true);
          this.photoService
            .upload({ dataUrl: photo }, 'CUSTOMER', customer.id, `client-${customer.id}.jpg`)
            .then((result) => this.ops.updateCustomer(customer.id, { photoUrl: result.url }).subscribe())
            .catch(() => {})
            .finally(() => this.uploadingPhoto.set(false));
        }
      },
      error: (err) => {
        const backendError = err?.error?.error;
        this.error.set(backendError || 'Impossible d’enregistrer le client');
      }
    });
  }
}
