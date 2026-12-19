import { Component, OnInit, signal, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AtelierService, InventoryItem } from '../../core/services/atelier.service';

@Component({
  selector: 'app-inventory',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="page">
      <div class="page-header">
        <a routerLink="/" class="af-btn af-btn-outline">← Accueil</a>
        <h1>📦 Stocks & Fournitures</h1>
        <button class="af-btn af-btn-primary" (click)="showForm.set(!showForm())">+ Nouvel article</button>
      </div>

      @if (showForm()) {
        <form class="af-card" (ngSubmit)="createItem()">
          <div class="grid-2">
            <div class="af-field"><label>Nom *</label><input name="name" [(ngModel)]="name" placeholder="Ex: Fil noir" required /></div>
            <div class="af-field">
              <label>Catégorie</label>
              <select name="category" [(ngModel)]="category">
                <option value="Tissu">Tissu</option>
                <option value="Fil">Fil</option>
                <option value="Boutons">Boutons</option>
                <option value="Fermetures">Fermetures</option>
                <option value="Aiguilles">Aiguilles</option>
                <option value="Accessoires">Accessoires</option>
              </select>
            </div>
            <div class="af-field"><label>Quantité initiale</label><input type="number" name="quantity" [(ngModel)]="quantity" min="0" /></div>
            <div class="af-field"><label>Avertir si le stock tombe à</label><input type="number" name="alertThreshold" [(ngModel)]="alertThreshold" min="0" /></div>
          </div>
          <button type="submit" class="af-btn af-btn-primary">Enregistrer</button>
        </form>
      }

      <div class="list-grid">
        @for (item of items(); track item.id) {
          <div class="af-card" [class.low]="item.lowStock">
            <div class="item-top">
              <strong>{{ item.name }}</strong>
              @if (item.lowStock) { <span class="badge-low">Stock bas</span> }
            </div>
            <div class="qty">{{ item.quantity }} {{ item.unit }}</div>
            <div class="actions">
              <button class="af-btn af-btn-outline" (click)="move(item.id, 'IN')">➕ J'en ajoute 1</button>
              <button class="af-btn af-btn-outline" (click)="move(item.id, 'OUT')">➖ J'en utilise 1</button>
            </div>
          </div>
        } @empty {
          <div class="af-card muted">Aucun article en stock.</div>
        }
      </div>
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.Eager,
  styles: [`
    .page { max-width: 1080px; margin: 0 auto; padding: 1rem; display: flex; flex-direction: column; gap: 1rem; }
    .page-header { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 0.75rem; h1 { margin: 0; color: var(--af-primary); } }
    .grid-2 { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 0.75rem; }
    .list-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(250px, 1fr)); gap: 1rem; }
    .low { border-color: var(--af-warning); }
    .item-top { display: flex; justify-content: space-between; align-items: center; }
    .badge-low { background: var(--af-warning); color: #fff; padding: 0.2rem 0.55rem; border-radius: 999px; font-size: 0.75rem; font-weight: 700; }
    .qty { font-size: 1.4rem; font-weight: 800; color: var(--af-primary); margin: 0.5rem 0; }
    .actions { display: flex; gap: 0.5rem; button { flex: 1; } }
    .muted { color: var(--af-text-muted); }
  `]
})
export class InventoryComponent implements OnInit {
  items = signal<InventoryItem[]>([]);
  showForm = signal(false);

  name = '';
  category = 'Tissu';
  unit = 'mètre';
  quantity = 0;
  alertThreshold = 5;

  constructor(private readonly atelier: AtelierService) {}

  ngOnInit(): void { this.load(); }

  load(): void {
    this.atelier.listInventory().subscribe((list) => this.items.set(list));
  }

  createItem(): void {
    this.atelier.createInventoryItem({
      name: this.name, category: this.category, unit: this.unit, quantity: this.quantity, alertThreshold: this.alertThreshold
    }).subscribe(() => {
      this.name = '';
      this.showForm.set(false);
      this.load();
    });
  }

  move(id: string, movementType: 'IN' | 'OUT'): void {
    this.atelier.recordStockMovement(id, { movementType, quantity: 1 }).subscribe(() => this.load());
  }
}
