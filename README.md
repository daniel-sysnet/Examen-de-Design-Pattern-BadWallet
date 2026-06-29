# BadWallet — Design Pattern L3 S2 2026

Projet scindé en **deux microservices Spring Boot indépendants**, conformément au sujet d'examen :

| Service | Port | Rôle |
|---|---|---|
| `badwallet-api` | 8080 | Gestion des portefeuilles (wallets), dépôts, retraits, transferts, paiements, historique. Expose aussi un **proxy** vers `payment-service` pour la Partie 2 du sujet. |
| `payment-service` | 8081 | Gestion des factures (ISM, WOYAFAL, SENELEC, SENCODI...) : consultation, filtrage par unité/période, paiement, seeding. |

`badwallet-api` consomme `payment-service` via de vrais appels HTTP (`RestTemplate`), pas via un appel Java direct. C'est le point qui manquait dans la version mono-module précédente.

## Architecture des dossiers

```
badwallet-design-pattern/
├── pom.xml                          ← POM parent (agrège les 2 modules)
├── docker-compose.yml               ← lance les 2 services ensemble
├── test-api-endpoints.http          ← requêtes de test (REST Client)
│
├── badwallet-api/                   ← Module 1 (port 8080)
│   ├── pom.xml
│   └── src/main/java/com/example/badwallet_api/
│       ├── BadwalletApiApplication.java
│       ├── controller/
│       │   ├── WalletController.java     (endpoints 1.1 à 1.11)
│       │   └── ProxyController.java      (endpoints 2.2 à 2.4 — vrai proxy HTTP)
│       ├── client/
│       │   └── PaymentServiceClient.java (appelle payment-service en HTTP)
│       ├── service/
│       │   └── WalletService.java
│       ├── repository/
│       │   ├── WalletRepository.java
│       │   └── TransactionRepository.java
│       ├── entity/
│       │   ├── Wallet.java
│       │   └── Transaction.java
│       └── dto/
│           ├── ... (DTOs wallet/transaction)
│           ├── FactureResponse.java       (miroir, désérialise payment-service)
│           └── FacturesListResponse.java  (miroir, désérialise payment-service)
│
└── payment-service/                 ← Module 2 (port 8081)
    ├── pom.xml
    └── src/main/java/com/example/payment_service/
        ├── PaymentServiceApplication.java
        ├── controller/
        │   └── FactureController.java     (/api/factures/**)
        ├── service/
        │   └── FactureService.java
        ├── repository/
        │   └── FactureRepository.java
        ├── entity/
        │   └── Facture.java
        └── dto/
            ├── FactureResponse.java
            ├── FacturesListResponse.java
            └── SeedFacturesRequest.java
```

## Communication entre services

```
Client HTTP
    │
    ▼
badwallet-api (8080)
    │
    ├── WalletController  ──► WalletService ──► WalletRepository / TransactionRepository (H2 walletdb)
    │
    └── ProxyController   ──► PaymentServiceClient ──HTTP──► payment-service (8081)
                                                                   │
                                                                   ▼
                                                          FactureController ──► FactureService ──► FactureRepository (H2 paymentdb)
```

- `WalletService.pay()` et `WalletService.payFactures()` appellent `PaymentServiceClient` pour récupérer le **vrai montant** des factures (`getFactureByReference`) avant de débiter le wallet, au lieu de simuler un montant fixe.
- `WalletService.seedDatabase()` délègue la création des factures d'exemple à `payment-service` via `paymentServiceClient.seedFacturesForWallet(...)`.
- `ProxyController` ne contient plus aucune logique métier sur les factures : il relaie simplement vers `payment-service` et retourne la réponse.

## Démarrage

### Option 1 — deux terminaux (développement local)

```bash
# Terminal 1
cd payment-service
mvn spring-boot:run
# démarre sur http://localhost:8081

# Terminal 2
cd badwallet-api
mvn spring-boot:run
# démarre sur http://localhost:8080
```

⚠️ Démarrer `payment-service` **avant** `badwallet-api`, sinon les appels au seeding (1.1) ou aux paiements (1.9/1.10) échoueront tant que `payment-service` n'est pas up.

### Option 2 — Docker Compose

```bash
docker-compose up --build
```

(nécessite un `Dockerfile` dans chaque module — non fourni ici, à ajouter si vous voulez containeriser ; sinon utilisez l'option 1.)

### Build complet (les deux modules)

Depuis la racine :

```bash
mvn clean install
```

## Tester les endpoints

Ouvrez `test-api-endpoints.http` dans VS Code avec l'extension **REST Client**, et exécutez les requêtes dans l'ordre :

1. **Partie 1** (1.1 à 1.11) — contre `badwallet-api` (8080)
2. **Partie 2** (2.2 à 2.4) — proxy vers `payment-service`, toujours contre le port 8080
3. **Partie 3** (bonus) — accès direct à `payment-service` (8081), pour vérifier qu'il fonctionne en isolation

## Stratégie de versionning Git

Conformément au sujet, structurer le dépôt ainsi :

- `main` — code de production stable
- `develop` — branche d'intégration
- `feature/*` — une branche par endpoint (ou groupe), créée depuis `develop`, fusionnée dans `develop`

| Catégorie | Endpoint | Branche suggérée |
|---|---|---|
| Initialisation | `POST /api/wallets/seed` | `feature/wallet-seeder` |
| Gestion | `POST /api/wallets` | `feature/wallet-creation` |
| Gestion | `GET /api/wallets` | `feature/wallet-listing` |
| Gestion | `GET /api/wallets/{phone}` & `/balance` | `feature/wallet-consultation` |
| Transactions | `POST /api/wallets/{id}/deposit` | `feature/transaction-deposit` |
| Transactions | `POST /api/wallets/withdraw` | `feature/transaction-withdraw` |
| Transactions | `POST /api/wallets/transfer` | `feature/transaction-transfer` |
| Paiements | `POST /api/wallets/pay` & `/pay-factures` | `feature/payment-services` |
| Historique | `GET /api/wallets/{phone}/transactions` | `feature/transaction-history` |
| Proxy API | `GET /api/external/factures/...` | `feature/proxy-factures` |

Exemple de workflow :

```bash
git checkout develop
git checkout -b feature/proxy-factures
# ... développement, commits ...
git checkout develop
git merge feature/proxy-factures
git push origin develop
```

En fin de projet : `develop` est mergée dans `main` et taguée (`v1.0.0`).

## Livrable

Partager le lien du dépôt GitHub à `douvewane85@gmail.com`, objet :
`Examen de Design Pattern L3 S2 2026 - Nom et Prénom - Classe`
