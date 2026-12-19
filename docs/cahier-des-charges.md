# AtelierFlow — Cahier des charges fonctionnel et technique (v1.0)

> **Projet SaaS · Android · Desktop · Offline-first**  
> Cible prioritaire : Côte d'Ivoire (couturiers indépendants, petits ateliers de quartier, stylistes, maisons de couture).  
> Devise par défaut : **Franc CFA (FCFA / XOF)**.

---

## 1. Présentation du projet

### 1.1. Vision
AtelierFlow est une application de gestion complète destinée aux ateliers de couture, stylistes, couturiers indépendants et maisons de couture. Elle permet de gérer toute l'activité d'un atelier depuis une seule application :
- Clients et coordonnées
- Mensurations
- Modèles et vêtements
- Commandes
- Confection et production
- Paiements et dépenses
- Stocks et fournitures
- Employés et collaborateurs
- Rendez-vous et livraisons
- Rapports et statistiques

**Principe fondamental :** un couturier doit pouvoir utiliser AtelierFlow sans avoir besoin de connaissances informatiques particulières, y compris s'il est peu à l'aise avec la lecture et l'écriture.

### 1.2. Public cible
| Utilisateur | Besoin |
| :--- | :--- |
| Couturier indépendant | Gérer seul son activité |
| Petit atelier de quartier | Organiser les commandes et les clients |
| Maison de couture | Gérer une équipe et plusieurs productions |
| Styliste | Suivre ses créations et commandes |

---

## 2. Objectifs fonctionnels
AtelierFlow résout les problèmes quotidiens des ateliers :
- Oublier les mensurations d'un client.
- Perdre des informations sur une commande.
- Confondre les dates de livraison.
- Ne pas savoir quelles commandes sont en retard.
- Perdre le suivi des acomptes et soldes.
- Ne pas connaître les dépenses réelles de l'atelier.
- Mal gérer les matières premières.
- Ne pas savoir quel employé travaille sur quelle commande.

---

## 3. Modules fonctionnels

### Module A — Tableau de bord
Présente immédiatement :
- Commandes en cours, terminées, en retard
- Clients enregistrés
- Paiements reçus et soldes à récupérer
- Dépenses du mois
- Prochaines livraisons
Les informations importantes sont visuelles, avec des couleurs et des icônes compréhensibles.

### Module B — Gestion des clients
Chaque client possède une fiche : nom et prénom, téléphone, photo facultative, adresse/quartier facultatif, historique des commandes, mensurations, observations particulières.  
Fonctions : ajouter, modifier, rechercher par nom ou téléphone, consulter l'historique, retrouver rapidement ses anciennes mensurations.

### Module C — Mensurations
Module central permettant d'enregistrer les mensurations personnalisables selon le type de vêtement (robe, chemise, pantalon, ensemble traditionnel, etc.) : tour de poitrine, taille, bassin, longueur vêtement, manches, épaules, tour de bras, longueur pantalon, cuisse, entrejambe, etc.  
Fonctions indispensables : plusieurs séries par client, conservation des anciennes mesures, date associée, commentaires, duplication d'une ancienne série pour modification, photo ou schéma de référence.

### Module D — Modèles et créations
Enregistrement des modèles : nom, photo, catégorie personnalisable (Robe, Chemise, Pantalon, Costume, Ensemble traditionnel, Tenue de cérémonie, Autres), description, type de tissu, instructions de confection, prix indicatif facultatif, temps estimé facultatif. Un modèle peut être associé à plusieurs commandes.

### Module E — Gestion des commandes
Chaque commande contient : numéro unique, client, vêtement(s) ou modèle(s), mensurations utilisées, photo de référence, quantité, prix convenu, acompte, reste à payer, date de création, date prévue de livraison, instructions particulières, responsable de confection.  
Statuts possibles : *Nouvelle commande*, *En attente de tissu*, *En préparation*, *En confection*, *En finition*, *Prête*, *Livrée*, *Annulée*.

### Module F — Suivi de production
Progression par vêtement / tâche (ex. Prise des mensurations, Découpe du tissu, Confection, Finitions, Livraison) : affecter une tâche à un employé, modifier l'état, ajouter des commentaires, suivre les retards, consulter l'avancement global.

### Module G — Paiements et finances
Gestion simple des finances : acomptes, paiements complémentaires, calcul automatique du solde, paiements complets, historique des transactions, dépenses, recettes, estimation du résultat.  
Moyens de paiement : Espèces, Mobile Money (enregistrement manuel d'un paiement effectué à l'extérieur), Virement, Autre personnalisable.

### Module H — Gestion des stocks
Suivi des fournitures (tissus, fils, boutons, fermetures, aiguilles, accessoires, autres) : ajouter un article, définir une quantité, entrées/sorties, seuil d'alerte, historique des mouvements, rattachement facultatif à une commande.

### Module I — Calendrier et livraisons
Calendrier des livraisons, rendez-vous clients, commandes à livrer, commandes en retard, alertes visuelles, recherche par période.

### Module J — Gestion de l'équipe
Ajouter un employé, définir son rôle, lui attribuer des commandes et des tâches, suivre ses tâches en cours, consulter son activité.

### Module K — Rapports et statistiques
Chiffre d'affaires sur une période, total encaissé, soldes clients, dépenses, commandes terminées/en retard, articles les plus utilisés, activité des employés, export PDF ou CSV.

---

## 4. Expérience utilisateur et design
- **Principes obligatoires :** gros boutons, icônes explicites, textes courts, navigation simple, peu de formulaires par écran, couleurs faciles à distinguer, actions principales toujours accessibles.
- **Palette :** Fond blanc cassé (`#F8F9F6`), couleur principale vert profond (`#1B4332`), actions positives vert (`#2D6A4F`), alertes orange (`#E07A22`), erreurs rouge (`#C1121F`), texte gris foncé (`#1F2933`).
- **Typographie :** `Inter` ou `Noto Sans`.
- **Deux modes :**
  - **Mode Simple** (couturier indépendant) : fonctions essentielles, navigation très visuelle.
  - **Mode Atelier** (maison de couture) : employés, production, stocks, statistiques avancées.

---

## 5. Android, Desktop et Mode hors connexion
- **Android (Capacitor) :** ajout client pendant prise de mesures, photo d'un modèle, création de commande, consultation tâches, enregistrement paiement, suivi livraisons.
- **Desktop :** gestion globale, commandes, stocks, employés, rapports financiers.
- **Offline-first :** enregistrement local (IndexedDB), consultation des données synchronisées, création de clients/commandes/paiements hors ligne, file d'attente de synchronisation, synchronisation automatique au retour d'Internet, gestion des conflits sans perte de données, indicateur visuel permanent.

---

## 6. Architecture technique et Sécurité
- **Frontend :** Angular + TypeScript + Capacitor (Android) + IndexedDB (Dexie.js).
- **Backend :** Java 21 + Spring Boot (API REST) + Spring Security + JWT + Flyway.
- **Base de données :** PostgreSQL.
- **Conteneurisation & CI/CD :** Docker / Docker Compose + GitHub Actions.
- **Sécurité :** isolation stricte multi-tenant par `workshop_id`, mots de passe hashés (BCrypt), contrôle des permissions côté serveur (`OWNER`, `ADMIN`, `PRODUCTION_MANAGER`, `TAILOR`, `VIEWER`), validation serveur, journalisation des opérations sensibles (`AuditLog`), sauvegardes et restauration.
- **Contraintes commerciales :** aucune dépendance payante obligatoire (pas d'API IA, vocale ou Mobile Money payante obligatoire).

---

## 7. Décisions techniques validées (Phase 0)
1. **Stack de référence validée :** Angular + Capacitor + Java 21 / Spring Boot + PostgreSQL + Docker.
2. **Stockage des photos :** volume local Docker au lancement avec abstraction prête pour S3/MinIO.
3. **Numérotation offline des commandes :** numéro provisoire `AF-LOC-XXXX` hors ligne converti en numéro séquentiel définitif `AF-XXXXXX` à la synchronisation.
4. **Devise par défaut :** Franc CFA (`XOF` / `FCFA`), sans décimales.
