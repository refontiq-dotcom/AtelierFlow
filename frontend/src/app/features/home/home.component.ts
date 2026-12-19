import { Component, OnInit, computed, signal, ChangeDetectionStrategy } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { SyncEngineService } from '../../core/services/sync-engine.service';
import { OperationsService } from '../../core/services/operations.service';
import { OfflineDbService } from '../../core/services/offline-db.service';
import { Customer, Order } from '../../core/models/operations.models';
import { UiMode } from '../../core/models/auth.models';

interface ToolLink {
  label: string;
  subtitle: string;
  icon: string;
  route: string;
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
            Hors ligne · {{ sync.pendingCount() }} en attente
          } @else if (sync.isSyncing()) {
            Synchronisation...
          } @else if (sync.pendingCount() > 0) {
            {{ sync.pendingCount() }} en attente · Synchroniser
          } @else {
            Synchronisé
          }
        </button>
        <a routerLink="/settings" class="header-link">Paramètres</a>
        <button class="af-btn af-btn-outline mode-btn" (click)="toggleMode()">
          {{ uiMode() === 'SIMPLE' ? 'Voir les outils avancés' : 'Mode simplifié' }}
        </button>
        <button class="af-btn af-btn-outline mode-btn" (click)="logout()">Quitter</button>
      </div>
    </header>

    <main class="container">
      <section class="welcome">
        <p class="eyebrow">VOTRE ATELIER, EN TOUTE SIMPLICITÉ</p>
        <h1>Bonjour {{ user()?.fullName }}</h1>
        <p>Voici ce qui mérite votre attention aujourd'hui.</p>
      </section>

      @if (loading()) {
        <section class="af-card next-step">
          <p class="muted">Préparation de votre espace...</p>
        </section>
      } @else {
        <section class="af-card next-step">
          <div class="step-copy">
            <span class="step-label">VOTRE PROCHAINE ÉTAPE</span>
            <h2>{{ nextStep().title }}</h2>
            <p>{{ nextStep().description }}</p>
            @if (nextStep().detail) {
              <small>{{ nextStep().detail }}</small>
            }
          </div>
          <a class="af-btn af-btn-primary main-action" [routerLink]="nextStep().route" [queryParams]="nextStep().queryParams">
            {{ nextStep().action }} <span aria-hidden="true">→</span>
          </a>
        </section>

        <section class="overview">
          <a routerLink="/customers" class="af-card overview-item">
            <span class="overview-icon">👤</span>
            <strong>{{ customers().length }}</strong>
            <span>Client{{ customers().length > 1 ? 's' : '' }}</span>
          </a>
          <a routerLink="/orders" class="af-card overview-item">
            <span class="overview-icon">🧵</span>
            <strong>{{ orders().length }}</strong>
            <span>Commande{{ orders().length > 1 ? 's' : '' }}</span>
          </a>
          <a routerLink="/orders" class="af-card overview-item">
            <span class="overview-icon">⏳</span>
            <strong>{{ activeOrders().length }}</strong>
            <span>En cours</span>
          </a>
        </section>
      }

      <section class="essentials">
        <div class="section-heading">
          <div>
            <h2>Accès rapides</h2>
            <p>Les espaces utilisés au quotidien.</p>
          </div>
        </div>
        <div class="quick-links">
          <a routerLink="/customers" class="af-card quick-link"><span>👤</span><div><strong>Clients</strong><small>Coordonnées et mensurations</small></div><b>→</b></a>
          <a routerLink="/orders" class="af-card quick-link"><span>🧵</span><div><strong>Commandes</strong><small>Confection et paiements</small></div><b>→</b></a>
          <a routerLink="/calendar" class="af-card quick-link"><span>📅</span><div><strong>Rendez-vous</strong><small>Essayages et livraisons</small></div><b>→</b></a>
        </div>
      </section>

      <section class="tools-section">
        <button type="button" class="tools-toggle" (click)="showTools.set(!showTools())" [attr.aria-expanded]="showTools()">
          <span><strong>Outils complémentaires</strong><small>Stocks, dépenses, équipe et rapports</small></span>
          <span>{{ showTools() ? '−' : '+' }}</span>
        </button>
        @if (showTools()) {
          <div class="tools-grid">
            @for (tool of tools; track tool.route) {
              <a [routerLink]="tool.route" class="af-card tool-link">
                <span>{{ tool.icon }}</span><div><strong>{{ tool.label }}</strong><small>{{ tool.subtitle }}</small></div>
              </a>
            }
          </div>
        }
      </section>
    </main>
  `,
  changeDetection: ChangeDetectionStrategy.Eager,
  styles: [`
    .topbar { background: var(--af-primary); color: #fff; padding: .8rem 1.25rem; display:flex; flex-wrap:wrap; align-items:center; justify-content:space-between; gap:.75rem; }
    .topbar-left { display:flex; align-items:center; gap:.75rem; }
    .logo-dot { width:42px; height:42px; border-radius:12px; background:rgba(255,255,255,.18); display:grid; place-items:center; font-weight:800; }
    .workshop-name { font-weight:700; font-size:1.05rem; }
    .user-role { font-size:.85rem; opacity:.85; }
    .topbar-right { display:flex; align-items:center; gap:.5rem; flex-wrap:wrap; }
    .sync-badge { border:0; padding:.45rem .75rem; border-radius:999px; font-size:.82rem; font-weight:700; background:var(--af-success); color:#fff; cursor:pointer; }
    .sync-badge.offline { background:var(--af-warning); }
    .header-link { color:#fff; font-size:.9rem; font-weight:600; padding:.5rem; }
    .mode-btn { background:rgba(255,255,255,.12); color:#fff; border-color:rgba(255,255,255,.4); min-height:40px; padding:.5rem .8rem; font-size:.88rem; }
    .container { max-width:1040px; margin:1.5rem auto 3rem; padding:0 1rem; display:flex; flex-direction:column; gap:1.5rem; }
    .welcome h1 { margin:.15rem 0; color:var(--af-primary); font-size:clamp(1.65rem,4vw,2.2rem); }
    .welcome p { margin:0; color:var(--af-text-muted); }
    .eyebrow,.step-label { color:var(--af-success); font-size:.76rem; font-weight:800; letter-spacing:.08em; }
    .next-step { display:flex; align-items:center; justify-content:space-between; gap:1.5rem; padding:clamp(1.25rem,4vw,2rem); border:1px solid #bfd4c7; }
    .step-copy h2 { margin:.35rem 0; color:var(--af-primary); font-size:clamp(1.25rem,3vw,1.7rem); }
    .step-copy p { margin:.25rem 0; color:var(--af-text-muted); }
    .step-copy small { display:block; margin-top:.5rem; color:var(--af-text-muted); }
    .main-action { white-space:nowrap; }
    .overview { display:grid; grid-template-columns:repeat(3,minmax(0,1fr)); gap:.85rem; }
    .overview-item { display:flex; flex-direction:column; align-items:flex-start; gap:.2rem; text-decoration:none; color:var(--af-text); }
    .overview-item strong { color:var(--af-primary); font-size:1.55rem; }
    .overview-item span:last-child { color:var(--af-text-muted); font-size:.9rem; }
    .overview-icon { font-size:1.3rem; }
    .section-heading h2 { margin:0; color:var(--af-primary); font-size:1.2rem; }
    .section-heading p { margin:.2rem 0 0; color:var(--af-text-muted); font-size:.9rem; }
    .quick-links { display:grid; grid-template-columns:repeat(3,minmax(0,1fr)); gap:.85rem; margin-top:.8rem; }
    .quick-link,.tool-link { display:flex; align-items:center; gap:.8rem; text-decoration:none; color:inherit; }
    .quick-link > span,.tool-link > span { font-size:1.45rem; }
    .quick-link div,.tool-link div { display:flex; flex:1; min-width:0; flex-direction:column; }
    .quick-link strong,.tool-link strong { color:var(--af-primary); }
    .quick-link small,.tool-link small { color:var(--af-text-muted); font-size:.8rem; }
    .quick-link b { color:var(--af-primary); }
    .tools-section { border-top:1px solid var(--af-border); padding-top:1rem; }
    .tools-toggle { width:100%; display:flex; align-items:center; justify-content:space-between; border:0; background:transparent; padding:.5rem 0; color:var(--af-primary); text-align:left; cursor:pointer; font:inherit; }
    .tools-toggle span:first-child { display:flex; flex-direction:column; gap:.2rem; }
    .tools-toggle small { color:var(--af-text-muted); }
    .tools-toggle > span:last-child { font-size:1.5rem; }
    .tools-grid { display:grid; grid-template-columns:repeat(auto-fit,minmax(220px,1fr)); gap:.75rem; margin-top:.75rem; }
    .muted { color:var(--af-text-muted); }
    @media(max-width:680px) {
      .topbar { padding:.75rem; }
      .topbar-right { width:100%; }
      .next-step { align-items:stretch; flex-direction:column; }
      .main-action { width:100%; }
      .overview { gap:.5rem; }
      .overview-item { padding:.85rem; }
      .quick-links { grid-template-columns:1fr; }
    }
  `]
})
export class HomeComponent implements OnInit {
  readonly user;
  readonly uiMode;
  readonly customers = signal<Customer[]>([]);
  readonly orders = signal<Order[]>([]);
  readonly loading = signal(true);
  readonly showTools = signal(false);

  readonly activeOrders = computed(() => this.orders().filter((order) => !['DELIVERED', 'CANCELLED'].includes(order.status)));
  readonly nextStep = computed(() => {
    if (this.customers().length === 0) {
      return {
        title: 'Ajoutez votre premier client',
        description: 'Commencez simplement avec son nom et son numéro de téléphone. Les autres informations pourront être ajoutées plus tard.',
        detail: 'Étape 1 · Créer une fiche client',
        action: 'Ajouter un client',
        route: '/customers',
        queryParams: {}
      };
    }
    if (this.orders().length === 0) {
      return {
        title: 'Enregistrez votre première commande',
        description: 'Choisissez un client et indiquez la tenue à confectionner. Les mesures, photos et dates peuvent être complétées ensuite.',
        detail: 'Étape 2 · Démarrer une confection',
        action: 'Créer une commande',
        route: '/orders',
        queryParams: {}
      };
    }
    if (this.activeOrders().length > 0) {
      return {
        title: 'Reprenez le suivi de vos confections',
        description: 'Consultez les commandes en cours, mettez à jour leur avancement et retrouvez les paiements associés.',
        detail: `${this.activeOrders().length} commande(s) à suivre`,
        action: 'Voir les commandes',
        route: '/orders',
        queryParams: {}
      };
    }
    return {
      title: 'Votre atelier est à jour',
      description: 'Vous pouvez enregistrer une nouvelle commande ou consulter vos clients.',
      detail: 'Aucune commande en cours',
      action: 'Nouvelle commande',
      route: '/orders',
      queryParams: {}
    };
  });

  readonly tools: ToolLink[] = [
    { icon: '📏', label: 'Mensurations', subtitle: 'Fiches de mesures', route: '/measurements' },
    { icon: '👗', label: 'Modèles', subtitle: 'Catalogue de créations', route: '/models' },
    { icon: '📦', label: 'Stocks', subtitle: 'Tissus et fournitures', route: '/inventory' },
    { icon: '💸', label: 'Dépenses', subtitle: 'Charges de l’atelier', route: '/finances' },
    { icon: '⚙️', label: 'Production', subtitle: 'Travail des couturiers', route: '/production' },
    { icon: '👥', label: 'Équipe', subtitle: 'Membres et accès', route: '/team' },
    { icon: '📊', label: 'Rapports', subtitle: 'Bilan de l’atelier', route: '/dashboard' }
  ];

  constructor(
    private readonly auth: AuthService,
    readonly sync: SyncEngineService,
    private readonly ops: OperationsService,
    private readonly offlineDb: OfflineDbService
  ) {
    this.user = this.auth.user;
    this.uiMode = this.auth.uiMode;
    this.showTools.set(this.uiMode() === 'ATELIER');
  }

  async ngOnInit(): Promise<void> {
    try {
      const [cachedCustomers, cachedOrders] = await Promise.all([
        this.offlineDb.db.customers.toArray(),
        this.offlineDb.db.orders.toArray()
      ]);
      this.customers.set(cachedCustomers);
      this.orders.set(cachedOrders);
    } catch {
      // Le chargement serveur ci-dessous reste disponible si IndexedDB est inaccessible.
    }

    let remaining = 2;
    const finishRequest = () => {
      remaining -= 1;
      if (remaining === 0) this.loading.set(false);
    };

    this.ops.searchCustomers().subscribe({
      next: (customers) => {
        this.customers.set(customers);
        void this.offlineDb.db.customers.bulkPut(customers).catch(() => {});
        finishRequest();
      },
      error: () => finishRequest()
    });
    this.ops.listOrders().subscribe({
      next: (orders) => {
        this.orders.set(orders);
        void this.offlineDb.db.orders.bulkPut(orders).catch(() => {});
        finishRequest();
      },
      error: () => finishRequest()
    });
  }

  toggleMode(): void {
    const next: UiMode = this.uiMode() === 'SIMPLE' ? 'ATELIER' : 'SIMPLE';
    this.auth.setUiMode(next);
    this.showTools.set(next === 'ATELIER');
  }

  logout(): void {
    this.auth.logout();
  }
}
