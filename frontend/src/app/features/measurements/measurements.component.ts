import { Component, OnInit, signal, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import {
  Customer,
  GARMENT_MEASUREMENT_PRESETS,
  MeasurementItem,
  MeasurementProfile
} from '../../core/models/operations.models';
import { OperationsService } from '../../core/services/operations.service';
import { PhotoUploadService } from '../../core/services/photo-upload.service';

@Component({
  selector: 'app-measurements',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="page">
      <div class="page-header">
        <a routerLink="/" class="af-btn af-btn-outline">← Accueil</a>
        <h1>📏 Mensurations</h1>
        <button class="af-btn af-btn-primary" [disabled]="!selectedCustomerId()" (click)="openNewForm()">
          + Ajouter les mesures
        </button>
      </div>

      <div class="af-card">
        <div class="af-field" style="margin-bottom: 0;">
          <label>Choisir un client</label>
          <select [ngModel]="selectedCustomerId()" (ngModelChange)="onCustomerChange($event)">
            <option value="">-- Sélectionner un client --</option>
            @for (c of customers(); track c.id) {
              <option [value]="c.id">{{ c.fullName }} ({{ c.phone }})</option>
            }
          </select>
        </div>
      </div>

      @if (savedCustomerId() && !showForm()) {
        <section class="af-card next-step-card">
          <h2>Mensurations enregistrées</h2>
          <p>Vous pourrez compléter ou modifier ces mesures plus tard. La prochaine étape est de créer une commande si le client souhaite une tenue.</p>
          <a class="af-btn af-btn-primary" [routerLink]="['/orders']" [queryParams]="{ customerId: savedCustomerId() }">Créer une commande <span aria-hidden="true">→</span></a>
        </section>
      }

      @if (showForm()) {
        <form class="af-card" (ngSubmit)="saveProfile()">
          <h2>Nouvelle fiche de mesures</h2>
          <div class="grid-2">
            <div class="af-field">
              <label>Type de vêtement</label>
              <select name="garmentType" [(ngModel)]="garmentType" (ngModelChange)="applyPreset($event)">
                @for (type of garmentTypes; track type) {
                  <option [value]="type">{{ type }}</option>
                }
              </select>
            </div>
            <div class="af-field">
              <label>Nom de la fiche (facultatif)</label>
              <input name="label" [(ngModel)]="label" placeholder="Par défaut : {{ garmentType }}" />
            </div>
          </div>

          <p class="form-hint">Renseignez uniquement les mesures que vous connaissez. Les champs laissés vides seront ignorés et pourront être complétés plus tard.</p>
          <div class="measures-grid">
            @for (m of draftMeasurements; track $index) {
              <div class="measure-row">
                <input [(ngModel)]="m.name" [name]="'mname' + $index" placeholder="Nom de la mesure" />
                <input type="number" min="0" step="0.5" [(ngModel)]="m.valueCm" [name]="'mval' + $index" placeholder="cm" />
                <span class="unit">cm</span>
              </div>
            }
          </div>

          <div class="af-field photo-field">
            <label>Photo de la tenue</label>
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

          <div class="form-actions">
            <button type="button" class="af-btn af-btn-outline" (click)="addCustomMeasure()">+ Mesure libre</button>
            <button type="submit" class="af-btn af-btn-primary" [disabled]="uploadingPhoto()">Enregistrer les mesures</button>
          </div>
        </form>
      }

      <div class="profiles-list">
        @for (p of profiles(); track p.id) {
          <div class="af-card profile-card">
            @if (p.photoUrl) {
              <img
                [src]="photoService.fullFileUrl(p.photoUrl)"
                alt="{{ p.label }}"
                class="profile-photo"
              />
            }
            <div class="profile-head">
              <div>
                <span class="badge">{{ p.garmentType }}</span>
                <h3>{{ p.label }}</h3>
                <small>Date : {{ p.takenAt }}</small>
              </div>
              <button class="af-btn af-btn-outline" (click)="duplicate(p.id)">📋 Copier</button>
            </div>
            <div class="chips">
              @for (m of p.measurements; track m.name) {
                <div class="chip">
                  <span>{{ m.name }}</span>
                  <strong>{{ m.valueCm }} {{ m.unit }}</strong>
                </div>
              }
            </div>
          </div>
        } @empty {
          @if (selectedCustomerId()) {
            <div class="af-card empty">Aucune mensuration enregistrée pour ce client.</div>
          }
        }
      </div>
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.Eager,
  styles: [`
    .page { max-width: 1080px; margin: 0 auto; padding: 1rem; display: flex; flex-direction: column; gap: 1rem; }
    .page-header { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 0.75rem; h1 { margin: 0; color: var(--af-primary); } }
    .grid-2 { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 0.75rem; }
    .measures-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(240px, 1fr)); gap: 0.65rem; margin: 1rem 0; }
    .measure-row {
      display: flex; align-items: center; gap: 0.4rem;
      input { min-height: 44px; border: 1.5px solid var(--af-border); border-radius: 8px; padding: 0.4rem 0.6rem; width: 100%; }
      input[type="number"] { max-width: 90px; font-weight: 700; }
      .unit { color: var(--af-text-muted); font-weight: 600; }
    }
    .form-actions { display: flex; flex-wrap: wrap; gap: 0.75rem; justify-content: space-between; }
    .photo-field { margin-top: 1rem; }
    .photo-row { display: flex; align-items: center; gap: 0.75rem; }
    .photo-preview { width: 72px; height: 72px; object-fit: cover; border-radius: 10px; border: 2px solid var(--af-border); }
    .profile-photo { width: 100%; height: 150px; object-fit: cover; border-radius: 10px; margin-bottom: 0.75rem; }
    .profiles-list { display: flex; flex-direction: column; gap: 1rem; }
    .profile-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 0.75rem; h3 { margin: 0.25rem 0; color: var(--af-primary); } }
    .badge { display: inline-block; background: #E6F4EA; color: var(--af-primary); padding: 0.2rem 0.6rem; border-radius: 999px; font-size: 0.8rem; font-weight: 700; }
    .chips { display: grid; grid-template-columns: repeat(auto-fill, minmax(170px, 1fr)); gap: 0.5rem; margin-top: 0.75rem; }
    .chip { background: var(--af-bg); border: 1px solid var(--af-border); border-radius: 10px; padding: 0.5rem 0.75rem; display: flex; justify-content: space-between; align-items: center; }
    .empty { text-align: center; color: var(--af-text-muted); padding: 2rem; }
    .form-hint { margin:.25rem 0 .75rem; color:var(--af-text-muted); font-size:.9rem; }
    .next-step-card h2 { margin:0 0 .35rem; color:var(--af-primary); }
    .next-step-card p { color:var(--af-text-muted); }
  `]
})
export class MeasurementsComponent implements OnInit {
  customers = signal<Customer[]>([]);
  selectedCustomerId = signal<string>('');
  profiles = signal<MeasurementProfile[]>([]);
  showForm = signal(false);
  savedCustomerId = signal<string | null>(null);

  garmentTypes = Object.keys(GARMENT_MEASUREMENT_PRESETS);
  garmentType = 'Robe';
  label = '';
  draftMeasurements: MeasurementItem[] = [];

  /** Photo choisie (dataURL) en attente d'upload après création du profil. */
  photoDataUrl = signal<string | null>(null);
  uploadingPhoto = signal(false);

  constructor(
    private readonly ops: OperationsService,
    public readonly photoService: PhotoUploadService,
    private readonly route: ActivatedRoute
  ) {}

  ngOnInit(): void {
    const paramId = this.route.snapshot.queryParamMap.get('customerId');
    this.ops.searchCustomers().subscribe((list) => {
      this.customers.set(list);
      if (paramId) {
        this.onCustomerChange(paramId);
        this.showForm.set(true);
      }
    });
    this.applyPreset(this.garmentType);
  }

  onCustomerChange(id: string): void {
    if (this.savedCustomerId() && id !== this.savedCustomerId()) this.savedCustomerId.set(null);
    this.selectedCustomerId.set(id);
    if (id) {
      this.ops.listMeasurements(id).subscribe((list) => this.profiles.set(list));
    } else {
      this.profiles.set([]);
    }
  }

  openNewForm(): void {
    this.showForm.set(!this.showForm());
    this.photoDataUrl.set(null);
    this.applyPreset(this.garmentType);
  }

  applyPreset(type: string): void {
    const names = GARMENT_MEASUREMENT_PRESETS[type] ?? GARMENT_MEASUREMENT_PRESETS['Autre'];
    this.draftMeasurements = names.map((name) => ({ name, valueCm: 0, unit: 'cm' }));
    if (!this.label) this.label = type;
  }

  addCustomMeasure(): void {
    this.draftMeasurements.push({ name: '', valueCm: 0, unit: 'cm' });
  }

  saveProfile(): void {
    const custId = this.selectedCustomerId();
    if (!custId) return;
    const valid = this.draftMeasurements.filter((m) => m.name.trim() && m.valueCm > 0);
    const label = this.label || this.garmentType;
    this.ops
      .createMeasurementProfile(custId, {
        garmentType: this.garmentType,
        label,
        measurements: valid
      })
      .subscribe((profile) => {
        const photo = this.photoDataUrl();
        this.showForm.set(false);
        this.savedCustomerId.set(custId);
        this.label = '';
        this.photoDataUrl.set(null);
        this.onCustomerChange(custId);

        // Upload de la photo (si réseau) puis rattachement au profil ; PATCH
        // complet car le backend rejoue la demande (garmentType + label + measurements).
        if (photo) {
          this.uploadingPhoto.set(true);
          this.photoService
            .upload({ dataUrl: photo }, 'MEASUREMENT', profile.id, `mesures-${profile.id}.jpg`)
            .then((result) =>
              this.ops
                .updateMeasurementProfile(profile.id, {
                  garmentType: this.garmentType,
                  label,
                  measurements: valid,
                  photoUrl: result.url
                })
                .subscribe(() => this.onCustomerChange(custId))
            )
            .catch(() => {})
            .finally(() => this.uploadingPhoto.set(false));
        }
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

  duplicate(profileId: string): void {
    this.ops.duplicateMeasurementProfile(profileId).subscribe(() => {
      this.onCustomerChange(this.selectedCustomerId());
    });
  }
}
