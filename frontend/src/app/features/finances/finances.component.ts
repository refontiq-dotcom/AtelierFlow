import { Component, OnInit, signal, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AtelierService, ExpenseItem } from '../../core/services/atelier.service';

@Component({
  selector: 'app-finances',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="page">
      <div class="page-header">
        <a routerLink="/" class="af-btn af-btn-outline">← Accueil</a>
        <h1>💸 Dépenses de l'atelier</h1>
        <button class="af-btn af-btn-primary" (click)="showForm.set(!showForm())">+ Nouvelle dépense</button>
      </div>

      @if (showForm()) {
        <form class="af-card" (ngSubmit)="createExpense()">
          <div class="grid-2">
            <div class="af-field">
              <label>Catégorie</label>
              <select name="category" [(ngModel)]="category">
                <option value="Tissu & Fournitures">Tissu & Fournitures</option>
                <option value="Électricité / Eau">Électricité / Eau</option>
                <option value="Loyer">Loyer</option>
                <option value="Salaires">Salaires</option>
                <option value="Entretien machine">Entretien machine</option>
                <option value="Autre">Autre</option>
              </select>
            </div>
            <div class="af-field"><label>Montant (FCFA) *</label><input type="number" name="amount" [(ngModel)]="amount" min="1" required /></div>
            <div class="af-field"><label>Description</label><input name="description" [(ngModel)]="description" placeholder="Ex: Achat fils et aiguilles" /></div>
          </div>
          <button type="submit" class="af-btn af-btn-primary">Enregistrer</button>
        </form>
      }

      <div class="af-card">
        @for (e of expenses(); track e.id) {
          <div class="row">
            <div>
              <strong>{{ e.category }}</strong>
              @if (e.description) { <div class="muted">{{ e.description }}</div> }
              <small class="muted">{{ e.expenseDate }}</small>
            </div>
            <strong class="amt">-{{ e.amount }} FCFA</strong>
          </div>
        } @empty {
          <p class="muted">Aucune dépense enregistrée.</p>
        }
      </div>
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.Eager,
  styles: [`
    .page { max-width: 1080px; margin: 0 auto; padding: 1rem; display: flex; flex-direction: column; gap: 1rem; }
    .page-header { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 0.75rem; h1 { margin: 0; color: var(--af-primary); } }
    .grid-2 { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 0.75rem; }
    .row { display: flex; justify-content: space-between; align-items: center; padding: 0.75rem 0; border-bottom: 1px solid var(--af-border); }
    .amt { color: var(--af-danger); font-size: 1.1rem; }
    .muted { color: var(--af-text-muted); font-size: 0.9rem; }
  `]
})
export class FinancesComponent implements OnInit {
  expenses = signal<ExpenseItem[]>([]);
  showForm = signal(false);
  category = 'Tissu & Fournitures';
  amount = 0;
  description = '';

  constructor(private readonly atelier: AtelierService) {}

  ngOnInit(): void { this.load(); }

  load(): void {
    this.atelier.listExpenses().subscribe((list) => this.expenses.set(list));
  }

  createExpense(): void {
    this.atelier.createExpense({ category: this.category, amount: this.amount, description: this.description || undefined })
      .subscribe(() => {
        this.amount = 0;
        this.description = '';
        this.showForm.set(false);
        this.load();
      });
  }
}
