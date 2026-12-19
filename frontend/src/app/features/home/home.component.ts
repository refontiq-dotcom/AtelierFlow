import { Component, computed, signal, ChangeDetectionStrategy } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { SyncEngineService } from '../../core/services/sync-engine.service';
import { UiMode } from '../../core/models/auth.models';

interface QuickTile {
  label: string;
  subtitle: string;
  icon: string;
  route: string;
  atelierOnly?: boolean;
}

@Component({
  selector: 'app-home',
  imports: [RouterLink],
  template: `
    <header class="topbar">
      <div class="topbar-left">
        <div class="logo-dot">AF</div>
        <div>
          <div class="workshop-name">{{ user()?.workshopName }}</div>
          <div class="user-role">{{ user()?.fullName }} · {{ user()?.currency }}</div>
        </div>
      </div>

      <div class="topbar-right">
        <button type="button" class="sync-badge" [class.offline]="!sync.isOnline() || sync.pendingCount() > 0" (click)="sync.syncNow()">
          @if (!sync.isOnline()) {
            Sans Internet ({{ sync.pendingCount() }} en attente)
          } @else if (sync.isSyncing()) {
            Mise à jour...
          } @else if (sync.pendingCount() > 0) {
            {{ sync.pendingCount() }} en attente · Mettre à jour
          } @else {
            À jour
          }
        </button>

        <button class="af-btn af-btn-outline mode-btn" (click)="toggleMode()">
          {{ uiMode() === 'SIMPLE' ? "Mode Atelier (toutes les pages)" : "Mode Simple" }}
        </button>

        <button class="af-btn af-btn-outline" (click)="logout()">Quitter</button>
      </div>
    </header>

    <main class="container">
      <section class="welcome-banner af-card">
        <h2>Bonjour {{ user()?.fullName }}</h2>
        <p>
          Vous voyez actuellement :
          <strong>{{ uiMode() === 'SIMPLE' ? 'le menu simple (essentiel)' : "le menu complet de l'atelier" }}</strong>
        </p>
      </section>

      <section class="tiles-grid">
        @for (tile of visibleTiles(); track tile.label) {
          <a [routerLink]="tile.route" class="af-card tile-btn">
            <span class="tile-icon">{{ tile.icon }}</span>
            <span class="tile-title">{{ tile.label }}</span>
            <span class="tile-sub">{{ tile.subtitle }}</span>
          </a>
        }
      </section>
    </main>
  `,
  changeDetection: ChangeDetectionStrategy.Eager,
  styles: [`
    .topbar {
      background: var(--af-primary);
      color: #fff;
      padding: 0.85rem 1.25rem;
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: space-between;
      gap: 0.75rem;
    }
    .topbar-left {
      display: flex;
      align-items: center;
      gap: 0.75rem;
    }
    .logo-dot {
      width: 42px;
      height: 42px;
      border-radius: 12px;
      background: rgba(255,255,255,0.18);
      display: grid;
      place-items: center;
      font-weight: 800;
    }
    .workshop-name { font-weight: 700; font-size: 1.05rem; }
    .user-role { font-size: 0.85rem; opacity: 0.85; }
    .topbar-right {
      display: flex;
      align-items: center;
      gap: 0.5rem;
      flex-wrap: wrap;
    }
    .sync-badge {
      padding: 0.4rem 0.75rem;
      border-radius: 999px;
      font-size: 0.85rem;
      font-weight: 600;
      background: var(--af-success);
      color: #fff;
      &.offline { background: var(--af-warning); }
    }
    .mode-btn {
      background: rgba(255,255,255,0.12);
      color: #fff;
      border-color: rgba(255,255,255,0.4);
    }
    .container {
      max-width: 1080px;
      margin: 1.25rem auto;
      padding: 0 1rem;
      display: flex;
      flex-direction: column;
      gap: 1.25rem;
    }
    .welcome-banner h2 { margin: 0 0 0.25rem; color: var(--af-primary); }
    .welcome-banner p { margin: 0; color: var(--af-text-muted); }
    .tiles-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(210px, 1fr));
      gap: 1rem;
    }
    .tile-btn {
      display: flex;
      flex-direction: column;
      align-items: flex-start;
      gap: 0.35rem;
      text-align: left;
      text-decoration: none;
      color: inherit;
      cursor: pointer;
      border: 2px solid var(--af-border);
      transition: border-color 0.15s ease, transform 0.1s ease;

      &:hover {
        border-color: var(--af-primary);
        transform: translateY(-2px);
      }
    }
    .tile-icon { font-size: 1.85rem; }
    .tile-title { font-size: 1.1rem; font-weight: 700; color: var(--af-primary); }
    .tile-sub { font-size: 0.88rem; color: var(--af-text-muted); }
  `]
})
export class HomeComponent {
  readonly user;
  readonly uiMode;

  private readonly allTiles: QuickTile[] = [
    { icon: '👤', label: 'Clients', subtitle: 'Ajouter ou chercher un client', route: '/customers' },
    { icon: '📏', label: 'Mensurations', subtitle: 'Prendre et garder les mesures', route: '/measurements' },
    { icon: '🧵', label: 'Commandes', subtitle: 'Suivre les tenues et délais', route: '/orders' },
    { icon: '💰', label: 'Paiements', subtitle: 'Acomptes et soldes FCFA', route: '/orders' },
    { icon: '📅', label: 'Calendrier', subtitle: 'Rendez-vous et essayages', route: '/calendar' },
    { icon: '⚙️', label: 'Paramètres', subtitle: 'Profil, atelier, synchronisation', route: '/settings' },
    { icon: '👗', label: 'Modèles', subtitle: 'Catalogue de créations', route: '/models', atelierOnly: true },
    { icon: '⚙️', label: 'Production', subtitle: 'Tâches par employé', route: '/production', atelierOnly: true },
    { icon: '📦', label: 'Stocks', subtitle: 'Tissus, fils et alertes', route: '/inventory', atelierOnly: true },
    { icon: '💸', label: 'Dépenses', subtitle: "Charges de l'atelier", route: '/finances', atelierOnly: true },
    { icon: '👥', label: 'Équipe', subtitle: 'Couturiers et accès', route: '/team', atelierOnly: true },
    { icon: '📊', label: 'Rapports', subtitle: "Bilan de l'atelier", route: '/dashboard', atelierOnly: true }
  ];

  readonly visibleTiles = computed(() =>
    this.allTiles.filter((t) => !t.atelierOnly || this.uiMode() === 'ATELIER')
  );

  constructor(private readonly auth: AuthService, readonly sync: SyncEngineService) {
    this.user = this.auth.user;
    this.uiMode = this.auth.uiMode;
  }

  toggleMode(): void {
    const next: UiMode = this.uiMode() === 'SIMPLE' ? 'ATELIER' : 'SIMPLE';
    this.auth.setUiMode(next);
  }

  logout(): void {
    this.auth.logout();
  }
}
