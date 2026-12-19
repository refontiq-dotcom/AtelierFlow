import { Injectable, computed, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { AuthResponse, LoginPayload, RegisterPayload, UiMode, UserSummary } from '../models/auth.models';
import { API_BASE_URL } from '../config';
import { OfflineDbService } from './offline-db.service';

const ACCESS_TOKEN_KEY = 'af_access_token';
const REFRESH_TOKEN_KEY = 'af_refresh_token';
const USER_KEY = 'af_user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly apiBase = `${API_BASE_URL}/auth`;
  private readonly usersApiBase = `${API_BASE_URL}/users`;

  private readonly _user = signal<UserSummary | null>(this.loadStoredUser());
  private readonly _uiMode = signal<UiMode>(this._user()?.preferredUiMode ?? 'SIMPLE');

  readonly user = this._user.asReadonly();
  readonly uiMode = this._uiMode.asReadonly();
  readonly isAuthenticated = computed(() => this._user() !== null && this.getAccessToken() !== null);

  constructor(
    private readonly http: HttpClient,
    private readonly router: Router,
    private readonly offlineDb: OfflineDbService
  ) {
    this.offlineDb.switchWorkshop(this._user()?.workshopId ?? null);
  }

  register(payload: RegisterPayload): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.apiBase}/register`, payload).pipe(
      tap((res) => this.persistSession(res))
    );
  }

  login(payload: LoginPayload): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.apiBase}/login`, payload).pipe(
      tap((res) => this.persistSession(res))
    );
  }

  logout(): void {
    const refreshToken = localStorage.getItem(REFRESH_TOKEN_KEY);
    if (refreshToken) {
      this.http.post(`${this.apiBase}/logout`, { refreshToken }).subscribe({ error: () => {} });
    }
    localStorage.removeItem(ACCESS_TOKEN_KEY);
    localStorage.removeItem(REFRESH_TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    this._user.set(null);
    this._uiMode.set('SIMPLE');
    // Les données hors ligne restent dans la base de leur atelier et ne sont pas supprimées.
    this.offlineDb.switchWorkshop(null);
    this.router.navigate(['/login']);
  }

  getAccessToken(): string | null {
    return localStorage.getItem(ACCESS_TOKEN_KEY);
  }

  setUiMode(mode: UiMode): void {
    this._uiMode.set(mode);
  }

  updateProfile(payload: { fullName: string; phone: string; email?: string }): Observable<UserSummary> {
    return this.http.patch<UserSummary>(`${this.usersApiBase}/self`, payload).pipe(
      tap((user) => this.updateStoredUser(user))
    );
  }

  updateWorkshop(payload: {
    name: string;
    phone?: string;
    city?: string;
    address?: string;
    currency: string;
    timezone: string;
  }): Observable<UserSummary> {
    return this.http.patch<UserSummary>(`${this.usersApiBase}/self/workshop`, payload).pipe(
      tap((user) => this.updateStoredUser(user))
    );
  }

  private updateStoredUser(user: UserSummary): void {
    localStorage.setItem(USER_KEY, JSON.stringify(user));
    this._user.set(user);
    this.offlineDb.switchWorkshop(user.workshopId);
  }

  private persistSession(res: AuthResponse): void {
    localStorage.setItem(ACCESS_TOKEN_KEY, res.accessToken);
    localStorage.setItem(REFRESH_TOKEN_KEY, res.refreshToken);
    localStorage.setItem(USER_KEY, JSON.stringify(res.user));
    this._user.set(res.user);
    this._uiMode.set(res.user.preferredUiMode);
    this.offlineDb.switchWorkshop(res.user.workshopId);
  }

  private loadStoredUser(): UserSummary | null {
    try {
      const raw = localStorage.getItem(USER_KEY);
      return raw ? (JSON.parse(raw) as UserSummary) : null;
    } catch {
      return null;
    }
  }
}
