import { environment } from '../../environments/environment';

/**
 * URL de base de l'API, paramétrée par environnement de build.
 *
 * Builds :
 *  - `ng serve` / `ng build --configuration development` → localhost:8080
 *  - `ng build --configuration android`                   → IP LAN du serveur de dev
 *  - `ng build` (production par défaut)                    → URL de production
 */
export const API_BASE_URL = environment.apiBaseUrl.replace(/\/$/, '');
