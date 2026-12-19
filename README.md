# AtelierFlow

SaaS de gestion complète d'ateliers de couture (Android, Desktop, Offline-first), conçu pour le marché ivoirien.

## Documentation
- [Cahier des charges complet](docs/cahier-des-charges.md)

## Structure du projet
- `backend/` — API REST Java 21 + Spring Boot 4.2.1 + Spring Security (JWT) + Flyway + PostgreSQL
- `frontend/` — Application Web/Desktop Angular + TypeScript (Mode Simple / Mode Atelier, thème Blanc cassé / Vert profond)
- `frontend/android/` — Projet Android Capacitor (APK hors-ligne, photo, synchronisation)
- `docker-compose.yml` — PostgreSQL + Backend pour le développement et le déploiement

## Démarrage rapide (Docker)
1. Copier `.env.example` vers `.env`.
2. Définir un mot de passe PostgreSQL unique et générer `ATELIERFLOW_JWT_SECRET` avec `openssl rand -base64 64`.
3. En production, remplacer `ATELIERFLOW_CORS_ORIGINS` par les origines HTTPS exactes du frontend (séparées par des virgules).
4. Démarrer les services :
```bash
docker compose up -d
```
- Backend API : `http://localhost:8080`
- Frontend Web : `http://localhost:4200`

## Build Android (Capacitor)
Prérequis : [SDK Android](https://developer.android.com/studio) (Android Studio suffit) + Java 21.

```bash
cd frontend
npm install
npm run android:apk    # build web + copie des assets + assembleDebug
# APK : android/app/build/outputs/apk/debug/app-debug.apk

npm run android:open   # ouvrir le projet dans Android Studio
```

- `android:sync` — rebuild web + `cap copy android` (à recharger à chaque itération frontend)
- `android:aab` — bundle de release pour le Play Store (nécessite une signature configurer)
- Backend : l'app Android pointe vers `http://localhost:8080` en développement ; pour un build de production, remplacer par l'URL du serveur dans `frontend/src/app/core/services/` (configurations `auth.service.ts`, `operations.service.ts`, `sync-engine.service.ts`).

## CI/CD
- `.github/workflows/ci.yml` — tests backend (Maven) + build frontend (npm) sur push/PR.
