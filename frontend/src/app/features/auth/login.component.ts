import { Component, signal, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-login',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="auth-page">
      <div class="af-card auth-card">
        <div class="brand">
          <div class="brand-badge">AF</div>
          <h1>AtelierFlow</h1>
          <p>Gérez votre atelier de couture simplement</p>
        </div>

        @if (error()) {
          <div class="af-alert-error">{{ error() }}</div>
        }

        <form (ngSubmit)="submit()">
          <div class="af-field">
            <label for="identifier">Numéro de téléphone (ou email)</label>
            <input id="identifier" name="identifier" [(ngModel)]="identifier" placeholder="Ex: +22507000000" required />
          </div>

          <div class="af-field">
            <label for="password">Mot de passe</label>
            <input id="password" name="password" type="password" [(ngModel)]="password" placeholder="Votre mot de passe" required />
          </div>

          <button type="submit" class="af-btn af-btn-primary full-width" [disabled]="loading()">
            {{ loading() ? 'Connexion...' : 'Se connecter' }}
          </button>
        </form>

        <div class="auth-footer">
          <span>Nouvel atelier ?</span>
          <a routerLink="/register" class="af-btn af-btn-outline full-width">Créer mon atelier</a>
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
    .auth-card {
      width: 100%;
      max-width: 420px;
    }
    .brand {
      text-align: center;
      margin-bottom: 1.5rem;
      h1 { margin: 0.5rem 0 0.25rem; color: var(--af-primary); font-size: 1.75rem; }
      p { margin: 0; color: var(--af-text-muted); font-size: 0.95rem; }
    }
    .brand-badge {
      width: 56px;
      height: 56px;
      margin: 0 auto;
      border-radius: 16px;
      background: var(--af-primary);
      color: #fff;
      display: grid;
      place-items: center;
      font-weight: 800;
      font-size: 1.35rem;
    }
    .full-width { width: 100%; }
    .auth-footer {
      margin-top: 1.25rem;
      padding-top: 1rem;
      border-top: 1px solid var(--af-border);
      display: flex;
      flex-direction: column;
      gap: 0.65rem;
      text-align: center;
      color: var(--af-text-muted);
    }
  `]
})
export class LoginComponent {
  identifier = '';
  password = '';
  loading = signal(false);
  error = signal<string | null>(null);

  constructor(private readonly auth: AuthService, private readonly router: Router) {}

  submit(): void {
    this.error.set(null);
    this.loading.set(true);
    this.auth.login({ identifier: this.identifier, password: this.password }).subscribe({
      next: () => this.router.navigate(['/']),
      error: (err) => {
        this.error.set(err?.error?.error ?? 'Connexion impossible. Vérifiez vos identifiants.');
        this.loading.set(false);
      }
    });
  }
}
