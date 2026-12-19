import { Component, OnInit, signal, ChangeDetectionStrategy } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AtelierService, DashboardSummary } from '../../core/services/atelier.service';

@Component({
  selector: 'app-dashboard',
  imports: [RouterLink],
  template: `
    <div class="page">
      <div class="page-header">
        <a routerLink="/" class="af-btn af-btn-outline">← Accueil</a>
        <h1>📊 Tableau de bord</h1>
        <button class="af-btn af-btn-primary" (click)="downloadCsv()">⬇️ Télécharger le rapport</button>
      </div>

      @if (summary(); as s) {
        <div class="kpi-grid">
          <div class="af-card kpi">
            <span class="kpi-label">Commandes en cours</span>
            <strong class="kpi-val">{{ s.inProgressOrders }}</strong>
          </div>
          <div class="af-card kpi warn">
            <span class="kpi-label">Commandes en retard</span>
            <strong class="kpi-val">{{ s.overdueOrders }}</strong>
          </div>
          <div class="af-card kpi ok">
            <span class="kpi-label">Paiements reçus</span>
            <strong class="kpi-val">{{ s.totalPaymentsReceived }} FCFA</strong>
          </div>
          <div class="af-card kpi warn">
            <span class="kpi-label">Soldes à récupérer</span>
            <strong class="kpi-val">{{ s.totalRemainingBalances }} FCFA</strong>
          </div>
          <div class="af-card kpi">
            <span class="kpi-label">Dépenses du mois</span>
            <strong class="kpi-val">{{ s.monthlyExpenses }} FCFA</strong>
          </div>
          <div class="af-card kpi">
            <span class="kpi-label">Alertes stock bas</span>
            <strong class="kpi-val">{{ s.lowStockItems }}</strong>
          </div>
        </div>

        <div class="af-card">
          <h2>📅 Prochaines livraisons</h2>
          @for (d of s.upcomingDeliveries; track d.orderId) {
            <div class="delivery-row" [class.overdue]="d.overdue">
              <div>
                <strong>{{ d.orderNumber }}</strong> — {{ d.customerName }}
              </div>
              <div>
                <span>{{ d.dueDate }}</span>
                @if (d.overdue) { <span class="tag-late">EN RETARD</span> }
              </div>
            </div>
          } @empty {
            <p class="muted">Aucune livraison planifiée.</p>
          }
        </div>
      } @else {
        <div class="af-card muted">Chargement des indicateurs...</div>
      }
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.Eager,
  styles: [`
    .page { max-width: 1080px; margin: 0 auto; padding: 1rem; display: flex; flex-direction: column; gap: 1rem; }
    .page-header { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 0.75rem; h1 { margin: 0; color: var(--af-primary); } }
    .kpi-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(200px, 1fr)); gap: 1rem; }
    .kpi { display: flex; flex-direction: column; gap: 0.35rem; }
    .kpi-label { color: var(--af-text-muted); font-size: 0.9rem; font-weight: 600; }
    .kpi-val { font-size: 1.5rem; color: var(--af-primary); }
    .kpi.ok .kpi-val { color: var(--af-success); }
    .kpi.warn .kpi-val { color: var(--af-warning); }
    .delivery-row { display: flex; justify-content: space-between; align-items: center; padding: 0.65rem 0; border-bottom: 1px solid var(--af-border); &.overdue { color: var(--af-danger); font-weight: 600; } }
    .tag-late { margin-left: 0.5rem; background: var(--af-danger); color: #fff; padding: 0.15rem 0.5rem; border-radius: 999px; font-size: 0.75rem; }
    .muted { color: var(--af-text-muted); }
  `]
})
export class DashboardComponent implements OnInit {
  summary = signal<DashboardSummary | null>(null);

  constructor(private readonly atelier: AtelierService) {}

  ngOnInit(): void {
    this.atelier.getDashboardSummary().subscribe({
      next: (s) => this.summary.set(s),
      error: () => {}
    });
  }

  downloadCsv(): void {
    this.atelier.exportOrdersCsv().subscribe((blob) => {
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = 'atelierflow-commandes.csv';
      a.click();
      URL.revokeObjectURL(url);
    });
  }
}
