import { Component, OnInit, signal, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { RoleCode } from '../../core/models/auth.models';
import { AtelierService, TeamMember } from '../../core/services/atelier.service';

@Component({
  selector: 'app-team',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="page">
      <div class="page-header">
        <a routerLink="/" class="af-btn af-btn-outline">← Accueil</a>
        <h1>👥 Équipe de l'atelier</h1>
        <button class="af-btn af-btn-primary" (click)="showForm.set(!showForm())">+ Ajouter un employé</button>
      </div>

      @if (showForm()) {
        @if (createError()) { <div class="af-alert-error">{{ createError() }}</div> }
        <form class="af-card" (ngSubmit)="createMember()">
          <div class="grid-2">
            <div class="af-field"><label>Nom complet *</label><input name="fullName" [(ngModel)]="fullName" required /></div>
            <div class="af-field"><label>Téléphone *</label><input name="phone" [(ngModel)]="phone" required /></div>
            <div class="af-field">
              <label>Rôle</label>
              <select name="role" [(ngModel)]="role">
                <option value="TAILOR">Couturier / Employé</option>
                <option value="PRODUCTION_MANAGER">Responsable de production</option>
                <option value="ADMIN">Administrateur</option>
                <option value="VIEWER">Consultation seule</option>
              </select>
            </div>
            <div class="af-field"><label>Mot de passe (8 à 72 caractères) *</label><input type="password" name="password" [(ngModel)]="password" minlength="8" maxlength="72" required /></div>
          </div>
          <button type="submit" class="af-btn af-btn-primary">Enregistrer l'employé</button>
        </form>
      }

      <div class="list-grid">
        @for (m of members(); track m.id) {
          <div class="af-card">
            <div class="name">{{ m.fullName }}</div>
            <div>📞 {{ m.phone }}</div>
            <span class="role-badge">{{ roleLabel(m.role) }}</span>
          </div>
        } @empty {
          <div class="af-card muted">Aucun collaborateur affiché.</div>
        }
      </div>
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.Eager,
  styles: [`
    .page { max-width: 1080px; margin: 0 auto; padding: 1rem; display: flex; flex-direction: column; gap: 1rem; }
    .page-header { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 0.75rem; h1 { margin: 0; color: var(--af-primary); } }
    .grid-2 { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 0.75rem; }
    .list-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(240px, 1fr)); gap: 1rem; }
    .name { font-weight: 700; font-size: 1.1rem; color: var(--af-primary); margin-bottom: 0.25rem; }
    .role-badge { display: inline-block; margin-top: 0.5rem; background: #E6F4EA; color: var(--af-primary); padding: 0.2rem 0.6rem; border-radius: 999px; font-size: 0.8rem; font-weight: 700; }
    .muted { color: var(--af-text-muted); }
  `]
})
export class TeamComponent implements OnInit {
  members = signal<TeamMember[]>([]);
  showForm = signal(false);

  fullName = '';
  phone = '';
  password = '';
  createError = signal<string | null>(null);
  role: RoleCode = 'TAILOR';

  constructor(private readonly atelier: AtelierService) {}

  /** Traduit le rôle technique en français simple. */
  roleLabel(role: RoleCode): string {
    switch (role) {
      case 'OWNER': return "Chef de l'atelier";
      case 'ADMIN': return 'Administrateur';
      case 'PRODUCTION_MANAGER': return 'Responsable de production';
      case 'TAILOR': return 'Couturier / Employé';
      case 'VIEWER': return 'Consultation seule';
      default: return role;
    }
  }

  ngOnInit(): void { this.load(); }

  load(): void {
    this.atelier.listTeam().subscribe({ next: (list) => this.members.set(list), error: () => {} });
  }

  createMember(): void {
    this.createError.set(null);
    if (this.password.length < 8 || this.password.length > 72) {
      this.createError.set('Le mot de passe doit contenir entre 8 et 72 caractères.');
      return;
    }
    if (new TextEncoder().encode(this.password).length > 72) {
      this.createError.set('Le mot de passe ne doit pas dépasser 72 octets en UTF-8.');
      return;
    }
    this.atelier.createTeamMember({ fullName: this.fullName, phone: this.phone, password: this.password, role: this.role })
      .subscribe(() => {
        this.fullName = '';
        this.phone = '';
        this.password = '';
        this.showForm.set(false);
        this.load();
      });
  }
}
