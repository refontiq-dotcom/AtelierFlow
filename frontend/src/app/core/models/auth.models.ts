export type RoleCode = 'OWNER' | 'ADMIN' | 'PRODUCTION_MANAGER' | 'TAILOR' | 'VIEWER';
export type UiMode = 'SIMPLE' | 'ATELIER';

export interface UserSummary {
  id: string;
  workshopId: string;
  workshopName: string;
  fullName: string;
  phone: string;
  email: string | null;
  role: RoleCode;
  preferredUiMode: UiMode;
  currency: string;
  timezone: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  user: UserSummary;
}

export interface RegisterPayload {
  workshopName: string;
  city?: string;
  address?: string;
  fullName: string;
  phone: string;
  email?: string;
  password: string;
  preferredUiMode: UiMode;
}

export interface LoginPayload {
  identifier: string;
  password: string;
}
