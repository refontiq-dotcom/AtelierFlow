import { Component, signal, computed, effect, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { AuthService } from '../../core/services/auth.service';
import { SyncEngineService } from '../../core/services/sync-engine.service';
import { OfflineDbService } from '../../core/services/offline-db.service';
import { OperationsService } from '../../core/services/operations.service';
import { UserSummary } from '../../core/models/auth.models';

@Component({
  selector: 'app-settings',
  standalone: true,
  imports: [FormsModule],
  template: `
    <div class="page">
      <div class="page-header">
        <a routerLink="/" class="af-btn af-btn-outline">← Accueil</a>
        <h1>⚙️ Paramètres</h1>
      </div>

      @if (success()) { <div class="af-alert-success">{{ success() }}</div> }
      @if (error()) { <div class="af-alert-error">{{ error() }}</div> }

      <!-- 1. Profil utilisateur -->
      <section class="af-card settings-section">
        <h2>👤 Mon profil</h2>
        <form (ngSubmit)="saveProfile()" class="form-grid">
          <div class="af-field">
            <label>Nom complet *</label>
            <input [(ngModel)]="profileForm.fullName" name="fullName" required />
          </div>
          <div class="af-field">
            <label>Téléphone *</label>
            <input [(ngModel)]="profileForm.phone" name="phone" type="tel" required />
          </div>
          <div class="af-field">
            <label>Email</label>
            <input [(ngModel)]="profileForm.email" name="email" type="email" />
          </div>
          <div class="af-field">
            <label>Nouveau mot de passe (laisser vide pour ne pas changer)</label>
            <input [(ngModel)]="profileForm.newPassword" name="newPassword" type="password" />
          </div>
          <div class="af-field">
            <label>Confirmer le nouveau mot de passe</label>
            <input [(ngModel)]="profileForm.confirmPassword" name="confirmPassword" type="password" />
          </div>
          <button type="submit" class="af-btn af-btn-primary" [disabled]="savingProfile()">
            {{ savingProfile() ? 'Enregistrement…' : 'Enregistrer le profil' }}
          </button>
        </form>
      </section>

      <!-- 2. Atelier -->
      <section class="af-card settings-section">
        <h2>🏭 Mon atelier</h2>
        <form (ngSubmit)="saveWorkshop()" class="form-grid">
          <div class="af-field full-width">
            <label>Nom de l'atelier *</label>
            <input [(ngModel)]="workshopForm.name" name="workshopName" required />
          </div>
          <div class="af-field">
            <label>Téléphone</label>
            <input [(ngModel)]="workshopForm.phone" name="workshopPhone" type="tel" />
          </div>
          <div class="af-field">
            <label>Ville</label>
            <input [(ngModel)]="workshopForm.city" name="workshopCity" />
          </div>
          <div class="af-field full-width">
            <label>Adresse</label>
            <input [(ngModel)]="workshopForm.address" name="workshopAddress" />
          </div>
          <div class="af-field">
            <label>Devise</label>
            <select [(ngModel)]="workshopForm.currency" name="currency">
              <option value="XOF">FCFA (XOF)</option>
              <option value="EUR">Euro (EUR)</option>
              <option value="USD">Dollar (USD)</option>
            </select>
          </div>
          <div class="af-field">
            <label>Fuseau horaire</label>
            <select [(ngModel)]="workshopForm.timezone" name="timezone">
              <option value="Africa/Abidjan">Abidjan (GMT)</option>
              <option value="Europe/Paris">Paris (GMT+1/+2)</option>
              <option value="UTC">UTC</option>
            </select>
          </div>
          <button type="submit" class="af-btn af-btn-primary" [disabled]="savingWorkshop()">
            {{ savingWorkshop() ? 'Enregistrement…' : 'Enregistrer l\'atelier' }}
          </button>
        </form>
      </section>

      <!-- 3. Apparence -->
      <section class="af-card settings-section">
        <h2>🎨 Apparence</h2>
        <div class="form-grid">
          <div class="af-field full-width">
            <label class="toggle-label">
              <input type="checkbox" [(ngModel)]="darkMode" name="darkMode" (change)="toggleDarkMode()" />
              <span>Mode sombre</span>
            </label>
          </div>
          <div class="af-field full-width">
            <label class="toggle-label">
              <input type="checkbox" [(ngModel)]="compactMode" name="compactMode" (change)="toggleCompactMode()" />
              <span>Mode compact (listes plus denses)</span>
            </label>
          </div>
        </div>
        <p class="hint">Le mode Simple / Atelier se change depuis la barre du haut.</p>
      </section>

      <!-- 4. Synchronisation -->
      <section class="af-card settings-section">
        <h2>🔄 Synchronisation</h2>
        <div class="sync-info">
          <div class="sync-row">
            <span>Statut :</span>
            <strong [class.online]="sync.isOnline()" [class.offline]="!sync.isOnline()">
              {{ sync.isOnline() ? '✅ En ligne' : '📴 Hors ligne' }}
            </strong>
          </div>
          <div class="sync-row">
            <span>Opérations en attente :</span>
            <strong>{{ sync.pendingCount() }}</strong>
          </div>
          <div class="sync-row">
            <span>Dernière sync :</span>
            <strong>{{ lastSyncLabel() }}</strong>
          </div>
        </div>
        <div class="sync-actions">
          <button class="af-btn af-btn-primary" (click)="forceSync()" [disabled]="sync.isSyncing()">
            {{ sync.isSyncing() ? 'Synchronisation…' : 'Forcer la synchronisation maintenant' }}
          </button>
          <button class="af-btn af-btn-danger" (click)="clearLocalCache()" [disabled]="sync.isSyncing()">
            Vider le cache local (déconnexion)
          </button>
        </div>
      </section>

      <!-- 5. Sauvegarde / Export -->
      <section class="af-card settings-section">
        <h2>💾 Sauvegarde & Données</h2>
        <div class="backup-actions">
          <button class="af-btn af-btn-outline" (click)="exportData()">
            📤 Exporter mes données (JSON)
          </button>
          <button class="af-btn af-btn-outline" (click)="importData()">
            📥 Importer des données
          </button>
          <input type="file" #fileInput accept=".json" hidden (change)="onFileImport($event)" />
        </div>
        <p class="hint">L'export inclut clients, commandes, rendez-vous, modèles, mensurations, paiements, stocks, dépenses, équipe.</p>
      </section>

      <!-- 6. Déconnexion -->
      <section class="af-card settings-section danger-zone">
        <h2>🚪 Session</h2>
        <button class="af-btn af-btn-danger" (click)="logout()">Se déconnecter</button>
      </section>
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.Eager,
  styles: [`
    .page { max-width: 800px; margin: 0 auto; padding: 1rem; display: flex; flex-direction: column; gap: 1.25rem; }
    .page-header { display: flex; align-items: center; gap: 1rem; h1 { margin: 0; color: var(--af-primary); } }
    .settings-section { display: flex; flex-direction: column; gap: 0.75rem; }
    .settings-section h2 { margin: 0 0 0.5rem; color: var(--af-primary); font-size: 1.1rem; border-bottom: 1px solid var(--af-border); padding-bottom: 0.5rem; }
    .form-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 0.75rem; align-items: end; }
    .af-field { display: flex; flex-direction: column; gap: 0.35rem; }
    .af-field.full-width { grid-column: 1 / -1; }
    .af-field label { font-size: 0.85rem; font-weight: 600; color: var(--af-text); }
    .af-field input, .af-field select, .af-field textarea {
      min-height: 44px; padding: 0.6rem 0.85rem; border: 1.5px solid var(--af-border);
      border-radius: 8px; font-size: 1rem; background: var(--af-surface); color: var(--af-text);
      &:focus { outline: none; border-color: var(--af-primary); }
    }
    .toggle-label { display: flex; align-items: center; gap: 0.6rem; cursor: pointer; font-size: 1rem; }
    .toggle-label input { width: 18px; height: 18px; accent-color: var(--af-primary); }
    .hint { margin: 0.5rem 0 0; font-size: 0.8rem; color: var(--af-text-muted); }
    .sync-info { display: flex; flex-direction: column; gap: 0.4rem; font-size: 0.95rem; }
    .sync-row { display: flex; justify-content: space-between; align-items: center; }
    .sync-row strong.online { color: #2D6A4F; }
    .sync-row strong.offline { color: #C1121F; }
    .sync-actions { display: flex; gap: 0.75rem; flex-wrap: wrap; margin-top: 0.5rem; }
    .backup-actions { display: flex; gap: 0.75rem; flex-wrap: wrap; }
    .danger-zone { border-top: 2px solid var(--af-danger); padding-top: 1rem; }
    .af-alert-success { background: #E8F5E9; color: #2E7D32; padding: 0.75rem 1rem; border-radius: 8px; border: 1px solid #C8E6C9; }
    .af-alert-error { background: #FDEDEC; color: #C1121F; padding: 0.75rem 1rem; border-radius: 8px; border: 1px solid #F5C6CB; }
  `]
})
export class SettingsComponent {
  readonly user = signal<UserSummary | null>(null);
  readonly sync: SyncEngineService;

  profileForm = {
    fullName: '',
    phone: '',
    email: '',
    newPassword: '',
    confirmPassword: ''
  };

  workshopForm = {
    name: '',
    phone: '',
    city: '',
    address: '',
    currency: 'XOF',
    timezone: 'Africa/Abidjan'
  };

  darkMode = false;
  compactMode = false;

  savingProfile = signal(false);
  savingWorkshop = signal(false);
  success = signal<string | null>(null);
  error = signal<string | null>(null);

  constructor(
    private readonly auth: AuthService,
    private readonly syncEngine: SyncEngineService,
    private readonly offlineDb: OfflineDbService,
    private readonly ops: OperationsService
  ) {
    this.sync = this.syncEngine;
    this.user.set(this.auth.user());
    effect(() => {
      const u = this.user();
      if (u) {
        this.profileForm.fullName = u.fullName;
        this.profileForm.phone = u.phone;
        this.profileForm.email = u.email ?? '';
        this.workshopForm.name = u.workshopName;
        this.workshopForm.currency = u.currency;
        this.workshopForm.timezone = u.timezone ?? 'Africa/Abidjan';
      }
    });
  }

  lastSyncLabel = computed(() => {
    const ls = this.sync.lastSyncAt();
    if (!ls) return 'Jamais';
    const diff = Date.now() - new Date(ls).getTime();
    if (diff < 60000) return 'à l\'instant';
    if (diff < 3600000) return `il y a ${Math.round(diff / 60000)} min`;
    if (diff < 86400000) return `il y a ${Math.round(diff / 3600000)} h`;
    return new Date(ls).toLocaleDateString('fr-FR');
  });

  private clearMessages() {
    this.success.set(null);
    this.error.set(null);
  }

  saveProfile(): void {
    this.clearMessages();
    if (this.profileForm.newPassword && this.profileForm.newPassword !== this.profileForm.confirmPassword) {
      this.error.set('Les mots de passe ne correspondent pas');
      return;
    }
    this.savingProfile.set(true);
    // TODO: appeler l'API PUT /users/me ou /auth/profile
    // Pour l'instant mise à jour locale seule
    this.auth.updateProfile({
      fullName: this.profileForm.fullName,
      phone: this.profileForm.phone,
      email: this.profileForm.email || undefined
    }).subscribe({
      next: () => {
        this.success.set('Profil mis à jour ✅');
        this.savingProfile.set(false);
      },
      error: (err) => {
        this.error.set(err?.error?.error || 'Erreur lors de la mise à jour');
        this.savingProfile.set(false);
      }
    });
  }

  saveWorkshop(): void {
    this.clearMessages();
    this.savingWorkshop.set(true);
    this.auth.updateWorkshop({
      name: this.workshopForm.name,
      phone: this.workshopForm.phone,
      city: this.workshopForm.city,
      address: this.workshopForm.address,
      currency: this.workshopForm.currency,
      timezone: this.workshopForm.timezone
    }).subscribe({
      next: () => {
        this.success.set('Atelier mis à jour ✅');
        this.savingWorkshop.set(false);
      },
      error: (err) => {
        this.error.set(err?.error?.error || 'Erreur lors de la mise à jour');
        this.savingWorkshop.set(false);
      }
    });
  }

  toggleDarkMode(): void {
    document.documentElement.classList.toggle('dark', this.darkMode);
    localStorage.setItem('darkMode', String(this.darkMode));
  }

  toggleCompactMode(): void {
    document.documentElement.classList.toggle('compact', this.compactMode);
    localStorage.setItem('compactMode', String(this.compactMode));
  }

  forceSync(): void {
    this.clearMessages();
    this.syncEngine.syncNow().then(
      () => this.success.set('Synchronisation terminée ✅'),
      (err: unknown) => this.error.set((err as any)?.error?.error || 'Échec de la synchronisation')
    );
  }

  clearLocalCache(): void {
    if (!confirm('Cela va vider toutes les données locales (IndexedDB) et vous déconnecter. Continuer ?')) return;
    this.offlineDb.clearAll().then(() => {
      this.auth.logout();
    });
  }

  exportData(): void {
    this.offlineDb.exportAll().then((json) => {
      const blob = new Blob([json], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `atelierflow-backup-${new Date().toISOString().slice(0,10)}.json`;
      a.click();
      URL.revokeObjectURL(url);
      this.success.set('Export téléchargé ✅');
    }).catch(() => this.error.set('Erreur lors de l\'export'));
  }

  importData(): void {
    const input = document.querySelector('input[type="file"]') as HTMLInputElement;
    input?.click();
  }

  onFileImport(event: Event): void {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      try {
        const data = JSON.parse(reader.result as string);
        this.offlineDb.importAll(data).then(() => {
          this.success.set('Import réussi — rechargez la page ✅');
        }).catch(() => this.error.set('Erreur lors de l\'import'));
      } catch {
        this.error.set('Fichier JSON invalide');
      }
    };
    reader.readAsText(file);
  }

  logout(): void {
    this.auth.logout();
  }
}