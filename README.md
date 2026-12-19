# AtelierFlow

<p align="center">
  <strong>Le logiciel de gestion conçu pour les ateliers de couture.</strong><br />
  Clients · Mensurations · Modèles · Commandes · Confection · Paiements · Stocks · Livraisons
</p>

<p align="center">
  <a href="https://github.com/refontiq-dotcom/AtelierFlow">Dépôt GitHub</a> ·
  <a href="https://portfolio.refontiq.com">Portfolio Refontiq</a> ·
  <a href="docs/cahier-des-charges.md">Cahier des charges</a>
</p>

<p align="center">
  <a href="https://github.com/refontiq-dotcom/AtelierFlow/actions/workflows/ci.yml"><img src="https://github.com/refontiq-dotcom/AtelierFlow/actions/workflows/ci.yml/badge.svg?branch=master" alt="AtelierFlow CI" /></a>
  <img src="https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white" alt="Java 21" />
  <img src="https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot 4.2" />
  <img src="https://img.shields.io/badge/Angular-22-DD0031?logo=angular&logoColor=white" alt="Angular 22" />
  <img src="https://img.shields.io/badge/TypeScript-6-3178C6?logo=typescript&logoColor=white" alt="TypeScript 6" />
  <img src="https://img.shields.io/badge/PostgreSQL-Database-4169E1?logo=postgresql&logoColor=white" alt="PostgreSQL" />
  <img src="https://img.shields.io/badge/Android-Capacitor-119EFF?logo=capacitor&logoColor=white" alt="Android with Capacitor" />
</p>

---

## Présentation

**AtelierFlow est une application SaaS de gestion destinée aux couturiers indépendants, petits ateliers de quartier, stylistes et maisons de couture.** Elle rassemble dans un même espace les informations et les opérations nécessaires au suivi quotidien d'un atelier : dossiers clients, mensurations, créations, commandes, confection, paiements, dépenses, fournitures, équipe et livraisons.

Le projet cible en priorité les réalités des ateliers en Côte d'Ivoire, avec le franc CFA (FCFA / XOF) comme devise de référence et une expérience pensée pour rester accessible aux personnes peu familières avec les outils numériques.

AtelierFlow est conçu pour être utilisé sur ordinateur et sur Android. L'architecture prévoit également le travail hors connexion et la synchronisation des opérations lorsque la connexion revient.

> **En une phrase :** AtelierFlow aide un atelier de couture à passer des cahiers et suivis dispersés à une gestion claire de ses clients, commandes et activités.

## Le problème auquel AtelierFlow répond

Dans un atelier, les informations sont souvent réparties entre des cahiers, des appels, des messages et des notes personnelles. Cela peut entraîner :

- des mensurations difficiles à retrouver ou devenues obsolètes ;
- des commandes oubliées ou mal renseignées ;
- des dates de livraison manquées ;
- un manque de visibilité sur l'avancement de la confection ;
- des erreurs dans le suivi des acomptes et des soldes ;
- une mauvaise visibilité sur les dépenses et les fournitures disponibles ;
- des difficultés à répartir le travail entre les collaborateurs.

AtelierFlow vise à réunir ces informations dans un outil unique, avec des parcours simples et des droits adaptés aux responsabilités de chacun.

## À qui s'adresse AtelierFlow ?

| Profil | Besoin principal |
|---|---|
| Couturier indépendant | Suivre ses clients, mesures, commandes et paiements |
| Petit atelier de quartier | Organiser les commandes et les dates de livraison |
| Styliste | Centraliser ses modèles, créations et références |
| Maison de couture | Coordonner l'équipe, la production et les stocks |

L'application prévoit deux niveaux d'expérience : **Mode Simple**, centré sur les besoins essentiels d'un indépendant, et **Mode Atelier**, destiné aux structures qui doivent organiser une équipe et plusieurs activités.

## Fonctionnalités et domaines métier

### 1. Tableau de bord

Une vue synthétique de l'activité de l'atelier :

- commandes en cours, terminées et en retard ;
- nombre de clients enregistrés ;
- paiements reçus et soldes restant à encaisser ;
- dépenses de la période ;
- prochaines livraisons et échéances importantes.

### 2. Clients et historique

- Création et mise à jour des fiches clients.
- Coordonnées et informations utiles au suivi.
- Recherche par nom ou numéro de téléphone.
- Historique des commandes d'un client.
- Accès aux mensurations et aux anciennes références.

### 3. Mensurations

- Enregistrement de plusieurs séries de mensurations par client.
- Mesures adaptées aux différents types de vêtements.
- Conservation de l'historique et de la date des prises de mesures.
- Commentaires et références utiles à la confection.
- Possibilité de retrouver les mesures utilisées pour une commande.

### 4. Modèles et créations

- Catalogue de modèles et de vêtements.
- Catégories personnalisables : robes, chemises, pantalons, costumes, ensembles traditionnels et autres créations.
- Photos et références visuelles.
- Descriptions, tissus et instructions de confection.
- Réutilisation d'un modèle dans plusieurs commandes.

### 5. Commandes et suivi client

- Création et consultation des commandes.
- Association à un client, un ou plusieurs vêtements et des références de mensurations.
- Prix convenu, acompte et solde restant.
- Date prévue de livraison et consignes particulières.
- Suivi des différents états de la commande.
- Historique des opérations liées à la commande.

### 6. Production et tâches

- Découpage du travail en étapes de confection.
- Affectation des tâches aux collaborateurs.
- Suivi de l'avancement et des tâches en attente.
- Mise à jour de l'état d'une tâche.
- Contrôle des retards et de la charge de travail.

### 7. Paiements et dépenses

Le suivi financier est orienté vers les besoins courants d'un atelier, et non vers des opérations bancaires.

- Enregistrement des acomptes et paiements complémentaires.
- Calcul du montant restant à payer.
- Historique des paiements par commande.
- Suivi des recettes et dépenses.
- Vue synthétique des montants encaissés et des soldes clients.
- Enregistrement manuel des paiements effectués par espèces, mobile money, virement ou autre moyen.

AtelierFlow sert au suivi interne des paiements déclarés dans l'atelier ; l'enregistrement d'un paiement mobile money ne signifie pas qu'une transaction est initiée ou exécutée par l'application.

### 8. Stocks et fournitures

- Référentiel des fournitures : tissus, fils, boutons, fermetures, aiguilles et accessoires.
- Suivi des quantités disponibles.
- Enregistrement des entrées et sorties.
- Seuils d'alerte et historique des mouvements.
- Association possible d'une consommation à une commande.

### 9. Calendrier, rendez-vous et livraisons

- Vue des prochaines échéances.
- Suivi des rendez-vous clients.
- Organisation des dates de livraison.
- Repérage des commandes en retard.
- Consultation des éléments à traiter sur une période.

### 10. Équipe et rôles

- Gestion des comptes collaborateurs.
- Attribution des rôles et responsabilités.
- Organisation du travail par tâches et commandes.
- Contrôle des actions selon les autorisations associées au rôle.

### 11. Rapports et statistiques

- Suivi de l'activité sur une période.
- Synthèse des commandes et livraisons.
- Consultation des recettes, paiements et dépenses.
- Suivi des soldes clients.
- Indicateurs liés aux stocks et à l'activité de l'équipe.
- Exports prévus selon les rapports disponibles dans l'application.

## Expérience utilisateur

L'interface s'appuie sur des principes adaptés au contexte d'un atelier :

- navigation simple et actions principales faciles à retrouver ;
- libellés courts et repères visuels ;
- formulaires limités à l'essentiel ;
- interface utilisable sur écran mobile et ordinateur ;
- deux modes d'utilisation selon la taille et l'organisation de l'atelier.

### Identité visuelle

| Élément | Référence |
|---|---|
| Fond | Blanc cassé — `#F8F9F6` |
| Couleur principale | Vert profond — `#1B4332` |
| Actions positives | Vert — `#2D6A4F` |
| Alertes | Orange — `#E07A22` |
| Erreurs | Rouge — `#C1121F` |
| Typographie | Inter ou Noto Sans |

## Architecture technique

AtelierFlow repose sur une architecture séparant l'interface utilisateur, l'API métier et la base de données.

| Couche | Technologies | Responsabilités |
|---|---|---|
| Frontend | Angular 22, TypeScript 6, RxJS | Interface web, navigation et interactions |
| Application Android | Capacitor 9 | Accès à l'application depuis Android et fonctionnalités natives intégrées |
| Backend | Java 21, Spring Boot 4.2 | API REST et règles métier |
| Sécurité | Spring Security, JWT | Authentification et contrôle des accès |
| Persistance | Spring Data JPA, Hibernate | Accès et gestion des données |
| Base de données | PostgreSQL | Stockage des données métier |
| Migrations | Flyway | Évolution versionnée du schéma |
| Stockage local frontend | IndexedDB avec Dexie | Persistance locale utilisée par les parcours hors connexion |
| Tests frontend | Vitest | Tests automatisés de l'interface |
| Tests backend | Maven, Spring Boot Test | Vérification des services et règles métier |
| Environnement | Docker Compose | Démarrage des services de développement |
| Intégration continue | GitHub Actions | Vérification backend, frontend et Android |

### Principes d'architecture

- **Séparation des responsabilités :** le frontend présente les parcours, tandis que le backend applique les règles métier.
- **Isolation des ateliers :** les données et opérations sont rattachées au contexte de l'atelier autorisé.
- **Contrôle côté serveur :** les autorisations ne reposent pas uniquement sur les éléments visibles dans l'interface.
- **Validation des entrées :** les données reçues par l'API sont contrôlées avant traitement.
- **Intégrité métier :** les opérations liées aux commandes, paiements, stocks et tâches appliquent des vérifications de cohérence.
- **Évolution contrôlée :** les changements du schéma PostgreSQL sont gérés par des migrations Flyway.
- **Sécurité des fichiers :** les pièces jointes acceptées sont contrôlées et stockées avec des noms et chemins maîtrisés.

### Organisation du dépôt

```text
AtelierFlow/
├── .github/
│   └── workflows/
│       └── ci.yml                 # Pipeline de vérification continue
├── backend/
│   ├── src/main/
│   │   ├── java/                  # API, sécurité, services et règles métier
│   │   └── resources/
│   │       └── db/migration/      # Migrations Flyway
│   └── pom.xml                    # Dépendances et build Maven
├── frontend/
│   ├── src/                       # Application Angular
│   ├── android/                   # Projet natif Android / Capacitor
│   ├── package.json               # Scripts et dépendances frontend
│   └── capacitor.config.ts        # Configuration Capacitor
├── docs/
│   └── cahier-des-charges.md      # Référence fonctionnelle et technique
├── .env.example                   # Modèle des variables d'environnement
├── docker-compose.yml             # Services de développement
└── README.md
```

## Sécurité et fiabilité

La sécurité fait partie des contrôles appliqués à l'application et à ses données. Le projet comprend notamment :

- authentification par jetons JWT ;
- politique de mot de passe et limitation des tentatives d'authentification ;
- contrôle des rôles sur les opérations protégées ;
- vérifications d'appartenance à l'atelier pour les opérations métier ;
- validation des données et limitation de la taille des requêtes ;
- protection du stockage et de la lecture des pièces jointes ;
- contrôle de cohérence des paiements et des commandes ;
- configuration CORS explicite ;
- secrets fournis par variables d'environnement, sans valeurs sensibles de secours dans le code ;
- gestion des erreurs sans exposition des détails internes au client.

Les paramètres de production doivent toujours être adaptés au domaine frontend, à l'infrastructure et aux secrets propres à l'environnement.

## Démarrer le projet en local

### Prérequis

- Git ;
- Java 21 ;
- Maven (ou le wrapper Maven si présent dans l'environnement) ;
- Node.js 24 recommandé pour reproduire la CI ;
- npm ;
- Docker et Docker Compose ;
- Android Studio et Android SDK uniquement pour compiler ou ouvrir l'application Android.

### 1. Cloner le dépôt

```bash
git clone https://github.com/refontiq-dotcom/AtelierFlow.git
cd AtelierFlow
```

### 2. Configurer l'environnement

Copier le fichier d'exemple :

```bash
cp .env.example .env
```

Définir des valeurs uniques pour les secrets et paramètres de base de données. Générer un secret JWT avec :

```bash
openssl rand -base64 64
```

Renseigner au minimum les variables suivantes dans le fichier `.env` :

| Variable | Utilité |
|---|---|
| `POSTGRES_DB` | Nom de la base PostgreSQL |
| `POSTGRES_USER` | Utilisateur PostgreSQL |
| `POSTGRES_PASSWORD` | Mot de passe PostgreSQL |
| `ATELIERFLOW_JWT_SECRET` | Secret de signature des jetons JWT |
| `ATELIERFLOW_CORS_ORIGINS` | Origines frontend autorisées, séparées par des virgules |

Ne jamais publier le fichier `.env`, ni intégrer de secrets réels dans un commit. En production, remplacer les origines locales CORS par les URL HTTPS exactes utilisées par le frontend.

### 3. Démarrer les services avec Docker

```bash
docker compose up -d
```

Les points d'accès de développement configurés par défaut sont :

- API backend : `http://localhost:8080`
- Frontend Angular : `http://localhost:4200` lorsqu'il est lancé avec le serveur de développement.

### 4. Lancer le frontend séparément

```bash
cd frontend
npm ci
npm start
```

L'application Angular est alors accessible sur `http://localhost:4200`.

### 5. Vérifier le backend

Depuis le dossier `backend/` :

```bash
mvn -B verify
```

Cette commande compile le backend et exécute les vérifications et tests Maven.

## Développement, tests et compilation

### Frontend

Depuis `frontend/` :

| Commande | Description |
|---|---|
| `npm ci` | Installer les dépendances verrouillées |
| `npm start` | Démarrer Angular en développement |
| `npm run build` | Compiler l'application frontend |
| `npm test` | Exécuter les tests Vitest |
| `npm run android:sync` | Compiler le frontend et synchroniser les ressources Android |
| `npm run android:open` | Ouvrir le projet Android dans Android Studio |
| `npm run android:apk` | Générer un APK Android de débogage |
| `npm run android:aab` | Générer un Android App Bundle de release |

### Backend

Depuis `backend/` :

```bash
mvn -B verify
```

### Application Android

Prérequis : Java 21, Android Studio et Android SDK configuré.

Depuis `frontend/` :

```bash
npm ci
npm run android:apk
```

L'APK de débogage est généré ici :

```text
frontend/android/app/build/outputs/apk/debug/app-debug.apk
```

Pour préparer un bundle de publication, la configuration de signature Android de release doit être renseignée avant d'utiliser `npm run android:aab`.

## Intégration continue

Le workflow [GitHub Actions](.github/workflows/ci.yml) s'exécute lors des pushs et des pull requests vers `main` et `master`.

Il vérifie trois ensembles :

1. **Backend :** exécution de `mvn -B verify`.
2. **Frontend :** installation reproductible, audit npm, compilation Angular et tests.
3. **Android :** compilation du frontend, synchronisation Capacitor et génération de l'APK Debug.

Les résultats du pipeline sont consultables dans l'onglet [Actions du dépôt](https://github.com/refontiq-dotcom/AtelierFlow/actions).

## Documentation complémentaire

- [Cahier des charges fonctionnel et technique](docs/cahier-des-charges.md)
- [Configuration d'environnement](.env.example)
- [Workflow CI](.github/workflows/ci.yml)

Le cahier des charges décrit la vision fonctionnelle, les utilisateurs cibles, les modules et les principes d'expérience utilisateur du produit.

## Périmètre et transparence

AtelierFlow évolue par étapes. La présence d'un domaine dans cette présentation décrit son périmètre fonctionnel et les capacités prévues ou représentées dans le projet ; elle ne signifie pas que chaque scénario métier est nécessairement finalisé ou déployé en production.

De même :

- la réussite de la CI valide les contrôles automatisés exécutés, pas l'ensemble des scénarios réels d'un atelier ;
- la génération d'un APK Debug ne signifie pas qu'une version signée est publiée sur le Play Store ;
- le suivi des paiements dans l'application ne constitue pas une passerelle bancaire ou un service d'exécution de transactions ;
- les fonctionnalités hors connexion dépendent des données et opérations effectivement prises en charge par le mécanisme local et la synchronisation.

Cette distinction permet de présenter le projet de manière précise et vérifiable.

## Vision produit

AtelierFlow a pour ambition de rendre la gestion numérique accessible aux ateliers de couture, y compris aux petites structures qui travaillent encore principalement avec des cahiers et des échanges informels.

L'objectif est de proposer un outil pratique au quotidien : facile à prendre en main, suffisamment structuré pour accompagner la croissance d'un atelier et adapté aux réalités du terrain.

## Projet et contact

- **Éditeur :** Refontiq
- **Dépôt :** [github.com/refontiq-dotcom/AtelierFlow](https://github.com/refontiq-dotcom/AtelierFlow)
- **Portfolio :** [portfolio.refontiq.com](https://portfolio.refontiq.com)

---

<p align="center">
  <sub>AtelierFlow — Organiser l'atelier, suivre chaque commande, livrer avec méthode.</sub>
</p>
