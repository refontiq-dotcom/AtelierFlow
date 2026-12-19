import { Component, signal, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { UiMode } from '../../core/models/auth.models';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-register',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="auth-page">
      <div class="af-card auth-card">
        <h1 class="title">Créer mon atelier</h1>
        <p class="subtitle">Commencez en quelques secondes</p>

        @if (error()) {
          <div class="af-alert-error">{{ error() }}</div>
        }

        <form (ngSubmit)="submit()">
          <div class="af-field">
            <label for="workshopName">Nom de l'atelier</label>
            <input id="workshopName" name="workshopName" [(ngModel)]="workshopName" placeholder="Ex: Atelier Élégance Abidjan" required />
          </div>

          <div class="af-field">
            <label for="fullName">Votre nom complet</label>
            <input id="fullName" name="fullName" [(ngModel)]="fullName" placeholder="Ex: Kouassi Yao" required />
          </div>

          <div class="af-field">
            <label for="phone">Téléphone</label>
            <input id="phone" name="phone" [(ngModel)]="phone" placeholder="Ex: +22507000000" required />
          </div>

          <div class="af-field">
            <label for="city">Ville / Commune</label>
            <input id="city" name="city" [(ngModel)]="city" placeholder="Ex: Cocody, Abidjan" />
          </div>

          <div class="af-field">
            <label for="uiMode">Comment travaillez-vous ?</label>
            <select id="uiMode" name="uiMode" [(ngModel)]="preferredUiMode">
              <option value="SIMPLE">Je travaille seul(e) (couturier indépendant)</option>
              <option value="ATELIER">J'ai une équipe (atelier ou maison de couture)</option>
            </select>
          </div>

          <div class="af-field">
            <label for="password">Mot de passe (8 à 72 caractères, 72 octets UTF-8 maximum)</label>
            <input id="password" name="password" type="password" [(ngModel)]="password" required minlength="8" maxlength="72" autocomplete="new-password" />
            <small>Utilisez une phrase facile à retenir, mais difficile à deviner.</small>
          </div>

          <button type="submit" class="af-btn af-btn-primary full-width" [disabled]="loading()">
            {{ loading() ? 'Création...' : 'Créer mon compte' }}
          </button>
        </form>

        <div class="auth-footer">
          <a routerLink="/login" class="af-btn af-btn-outline full-width">Déjà inscrit ? Se connecter</a>
        </div>
      </div>
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.Eager,
  styles: [`
    .auth-page {
      min-height: 100vh;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 1rem;
    }
    .auth-card { width: 100%; max-width: 460px; }
    .title { margin: 0 0 0.25rem; color: var(--af-primary); font-size: 1.5rem; text-align: center; }
    .subtitle { margin: 0 0 1.25rem; color: var(--af-text-muted); text-align: center; }
    .full-width { width: 100%; }
    .auth-footer { margin-top: 1rem; }
  `]
})
export class RegisterComponent {
  workshopName = '';
  fullName = '';
  phone = '';
  city = 'Abidjan';
  preferredUiMode: UiMode = 'SIMPLE';
  password = '';
  loading = signal(false);
  error = signal<string | null>(null);

  constructor(private readonly auth: AuthService, private readonly router: Router) {}

  submit(): void {
    this.error.set(null);
    if (this.password.length < 8 || this.password.length > 72) {
      this.error.set('Le mot de passe doit contenir entre 8 et 72 caractères.');
      return;
    }
    if (new TextEncoder().encode(this.password).length > 72) {
      this.error.set('Le mot de passe ne doit pas dépasser 72 octets en UTF-8.');
      return;
    }

    this.loading.set(true);
    this.auth.register({
      workshopName: this.workshopName,
      fullName: this.fullName,
      phone: this.phone,
      city: this.city,
      preferredUiMode: this.preferredUiMode,
      password: this.password
    }).subscribe({
      next: () => this.router.navigate(['/']),
      error: (err) => {
        this.error.set(err?.error?.error ?? 'Création impossible. Vérifiez les champs.');
        this.loading.set(false);
      }
    });
  }
}
