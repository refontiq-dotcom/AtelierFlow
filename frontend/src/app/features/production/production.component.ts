import { Component, OnInit, signal, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AtelierService, ProductionTask } from '../../core/services/atelier.service';

@Component({
  selector: 'app-production',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="page">
      <div class="page-header">
        <a routerLink="/" class="af-btn af-btn-outline">← Accueil</a>
        <h1>⚙️ Travail des couturiers</h1>
      </div>

      <div class="list-grid">
        @for (t of tasks(); track t.id) {
          <div class="af-card">
            <div class="top">
              <span class="badge">{{ t.orderNumber }}</span>
              <strong>{{ t.garmentLabel }}</strong>
            </div>
            <h3>{{ t.title }}</h3>
            @if (t.assignedToName) { <div class="muted">👤 {{ t.assignedToName }}</div> }
            <select [ngModel]="t.status" (ngModelChange)="updateStatus(t.id, $event)" class="status-select">
              <option value="TODO">À faire</option>
              <option value="IN_PROGRESS">En cours</option>
              <option value="DONE">Terminé</option>
            </select>
          </div>
        } @empty {
          <div class="af-card muted">Aucune tâche assignée pour le moment.</div>
        }
      </div>
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.Eager,
  styles: [`
    .page { max-width: 1080px; margin: 0 auto; padding: 1rem; display: flex; flex-direction: column; gap: 1rem; }
    .page-header { display: flex; align-items: center; gap: 1rem; h1 { margin: 0; color: var(--af-primary); } }
    .list-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 1rem; }
    .top { display: flex; align-items: center; gap: 0.5rem; }
    .badge { background: #E6F4EA; color: var(--af-primary); padding: 0.2rem 0.6rem; border-radius: 999px; font-weight: 700; font-size: 0.8rem; }
    h3 { margin: 0.5rem 0; color: var(--af-primary); }
    .status-select { margin-top: 0.75rem; width: 100%; min-height: 46px; border: 1.5px solid var(--af-border); border-radius: 10px; padding: 0.5rem; font-weight: 600; }
    .muted { color: var(--af-text-muted); }
  `]
})
export class ProductionComponent implements OnInit {
  tasks = signal<ProductionTask[]>([]);

  constructor(private readonly atelier: AtelierService) {}

  ngOnInit(): void { this.load(); }

  load(): void {
    this.atelier.listTasks().subscribe({ next: (list) => this.tasks.set(list), error: () => {} });
  }

  updateStatus(taskId: string, status: 'TODO' | 'IN_PROGRESS' | 'DONE'): void {
    this.atelier.updateTask(taskId, { status }).subscribe(() => this.load());
  }
}
