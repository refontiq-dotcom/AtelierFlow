import { Component, OnInit, signal, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ClothingModel } from '../../core/models/operations.models';
import { OperationsService } from '../../core/services/operations.service';
import { PhotoUploadService } from '../../core/services/photo-upload.service';

@Component({
  selector: 'app-models',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="page">
      <div class="page-header">
        <a routerLink="/" class="af-btn af-btn-outline">← Accueil</a>
        <h1>👗 Modèles & Créations</h1>
        <button class="af-btn af-btn-primary" (click)="showForm.set(!showForm())">
          {{ showForm() ? 'Fermer' : '+ Nouveau modèle' }}
        </button>
      </div>

      @if (showForm()) {
        <form class="af-card" (ngSubmit)="createModel()">
          <div class="grid-2">
            <div class="af-field">
              <label>Nom du modèle *</label>
              <input name="name" [(ngModel)]="name" placeholder="Ex: Boubou Brodé Royal" required />
            </div>
            <div class="af-field">
              <label>Catégorie *</label>
              <select name="category" [(ngModel)]="category">
                @for (cat of categories; track cat) {
                  <option [value]="cat">{{ cat }}</option>
                }
              </select>
            </div>
            <div class="af-field">
              <label>Type de tissu</label>
              <input name="fabricType" [(ngModel)]="fabricType" placeholder="Ex: Bazin riche, Wax" />
            </div>
            <div class="af-field">
              <label>Prix indicatif (FCFA)</label>
              <input type="number" name="indicativePrice" [(ngModel)]="indicativePrice" />
            </div>
            <div class="af-field photo-field">
              <label>Photo du modèle</label>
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
          <button type="submit" class="af-btn af-btn-primary" [disabled]="uploadingPhoto()">Enregistrer le modèle</button>
        </form>
      }

      <div class="models-grid">
        @for (m of models(); track m.id) {
          <div class="af-card model-card">
            @if (m.photoUrl) {
              <img [src]="photoService.fullFileUrl(m.photoUrl)" alt="{{ m.name }}" class="model-photo" />
            }
            <span class="badge">{{ m.category }}</span>
            <h3>{{ m.name }}</h3>
            @if (m.fabricType) { <div class="muted">Tissu : {{ m.fabricType }}</div> }
            @if (m.indicativePrice) { <div class="price">{{ m.indicativePrice }} FCFA</div> }
          </div>
        } @empty {
          <div class="af-card empty">Aucun modèle enregistré pour le moment.</div>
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
    .model-photo { width: 100%; height: 150px; object-fit: cover; border-radius: 10px; margin-bottom: 0.5rem; }
    .models-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(240px, 1fr)); gap: 1rem; }
    .model-card h3 { margin: 0.4rem 0; color: var(--af-primary); }
    .badge { display: inline-block; background: #E6F4EA; color: var(--af-primary); padding: 0.2rem 0.6rem; border-radius: 999px; font-size: 0.8rem; font-weight: 700; }
    .muted { color: var(--af-text-muted); font-size: 0.9rem; }
    .price { margin-top: 0.5rem; font-weight: 700; color: var(--af-success); font-size: 1.05rem; }
    .empty { text-align: center; color: var(--af-text-muted); padding: 2rem; }
  `]
})
export class ModelsComponent implements OnInit {
  models = signal<ClothingModel[]>([]);
  showForm = signal(false);
  categories = ['Robe', 'Chemise', 'Pantalon', 'Costume', 'Ensemble traditionnel', 'Tenue de cérémonie', 'Autres'];

  name = '';
  category = 'Robe';
  fabricType = '';
  indicativePrice: number | null = null;

  /** Photo choisie (dataURL) en attente d'upload après création du modèle. */
  photoDataUrl = signal<string | null>(null);
  uploadingPhoto = signal(false);

  constructor(
    private readonly ops: OperationsService,
    public readonly photoService: PhotoUploadService
  ) {}

  ngOnInit(): void {
    this.loadModels();
  }

  loadModels(): void {
    this.ops.listModels().subscribe((list) => this.models.set(list));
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

  createModel(): void {
    this.ops.createModel({
      name: this.name,
      category: this.category,
      fabricType: this.fabricType || undefined,
      indicativePrice: this.indicativePrice ?? undefined
    }).subscribe((model) => {
      const photo = this.photoDataUrl();
      this.name = '';
      this.fabricType = '';
      this.indicativePrice = null;
      this.photoDataUrl.set(null);
      this.showForm.set(false);
      this.loadModels();

      // Upload de la photo (si réseau) puis rattachement au modèle ; PATCH complet car
      // le backend rejoue la demande intégrale (name + category requis).
      if (photo) {
        this.uploadingPhoto.set(true);
        this.photoService
          .upload({ dataUrl: photo }, 'MODEL', model.id, `modele-${model.id}.jpg`)
          .then((result) =>
            this.ops
              .updateModel(model.id, {
                name: model.name,
                category: model.category,
                fabricType: model.fabricType,
                indicativePrice: model.indicativePrice,
                photoUrl: result.url
              })
              .subscribe(() => this.loadModels())
          )
          .catch(() => {})
          .finally(() => this.uploadingPhoto.set(false));
      }
    });
  }
}
