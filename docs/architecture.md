# Architecture du projet Skull – Lots 1 et 2

Document rédigé par Zakraf Rania (tests et documentation). Il décrit l'architecture telle qu'elle existe à la fin du Lot 2 (version du 29/11/2026) et ce qui a été vérifié lors des tests. Les points encore ouverts sont listés en section 11. Les passages propres au Lot 2 sont repérés par « (Lot 2) ».

## 1. Vue d'ensemble

L'application est découpée en **quatre services Spring Boot**, un par domaine, qui s'appuient sur une **base PostgreSQL** commune, et d'une **interface web** (front-end). Le tout est lancé par **Docker Compose**.

| Service | Rôle | Port hôte | Port conteneur |
|---|---|---|---|
| `frontend` | Interface web : inscription, connexion, tableau de bord, salon, table de jeu, administration | 8080 | 8080 |
| `player-service` | Utilisateurs, inscription, connexion, ban, signalements | 8081 | 8080 |
| `game-service` | Parties, règles du jeu, IA | 8082 | 8080 |
| `ladder-service` | Historique et classement | 8083 | 8080 |
| `market-service` | Marketplace d'apparences | 8084 | 8080 |
| `db` (PostgreSQL 16) | Persistance | 5432 | 5432 |

**État à la fin du Lot 2.** Le `player-service` (comptes, ban, signalements) et le `game-service` (parties, règles, IA) exposent des endpoints métier. Le `ladder-service` et le `market-service` démarrent et répondent sur `/ping`, en attendant le Lot 3 (historique, classement, marketplace, intégration). Le front-end s'appuie sur le `player-service` et, depuis le Lot 2, sur le `game-service`.

## 2. Infrastructure (Docker Compose)

- **Un Dockerfile par service**, y compris le front-end, construit avec Maven puis exécuté sur une image Java 21.
- **Base de données** : image `postgres:16`, base `skull`, données conservées dans le volume `db_data`.
- **Ordre de démarrage** : les services attendent que la base soit saine (`healthcheck` avec `pg_isready`, toutes les 5 secondes, 10 essais).
- **Configuration partagée** : un bloc `x-service-env` commun fournit à chaque service l'adresse de la base, les identifiants, la clé JWT et la durée de vie du token.
- **Variables d'environnement** (fichier `.env`, copié depuis `.env.example`, **jamais commité**) : `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `JWT_EXPIRATION_MS` (3 600 000 ms, soit 1 heure, par défaut), et pour le `player-service` `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `ADMIN_PSEUDO`. Le `game-service` utilise le **même `JWT_SECRET`** que le `player-service` (Lot 2).

Lancement :

```
cp .env.example .env
docker compose up --build -d
curl http://localhost:8081/ping
curl http://localhost:8082/ping
```

Le front-end est ensuite accessible sur `http://localhost:8080/`.

**Persistance vérifiée** : après `docker compose down` puis `docker compose up -d` (sans l'option `-v`), les comptes (Lot 1, test T35) et les parties (Lot 2, scénario L2-54) existent toujours. L'option `-v` supprime le volume et donc toutes les données.

## 3. Organisation du code

- Package de base : `fr.miage.skull.<service>` (pour le front-end : `fr.miage.skull.frontend`).
- Découpage MVC : `controller`, `service`, `repository`, `model`, `dto`.
- Gestion des erreurs centralisée, réponses d'erreur au format `ProblemDetail` (champs `type`, `title`, `status`, `detail`, `instance`, `timestamp`).
- **Documentation OpenAPI (Swagger)** : le `player-service` contient une classe de configuration `OpenApiConfig` et des annotations sur ses endpoints ; son interface est à `http://localhost:8081/swagger-ui/index.html` (vérifié : réponse 200). Le `game-service` a sa propre configuration OpenAPI avec le schéma `bearerAuth` ; son interface est à `http://localhost:8082/swagger-ui/index.html` (Lot 2, scénario L2-52).
- Build avec le wrapper Maven `./mvnw`.
- **Versions** (vérifiées dans les `pom.xml`, 20/11/2026) : Java 21 ; Spring Boot 4.1.2 pour `player-service` et `frontend`, 4.1.1 pour `game-service`, `ladder-service` et `market-service`. Le `player-service` a été migré de la version 3.3.3 à la 4.1.2 au début du Lot 2.

## 4. Le `game-service` (Lot 2)

Packages sous `fr.miage.skull.game` : `controller`, `service`, `engine`, `ai`, `mapper`, `security`.

| Couche | Rôle |
|---|---|
| `controller` | Endpoints REST des parties, `GlobalExceptionHandler` |
| `service` | `GameService` : création, rejoindre, quitter, lancer, jouer ; fait le lien entre le moteur, la base et le mapper |
| `engine` | **Moteur de règles en Java pur**, sans Spring : `GameEngine` (interface) et `SkullGameEngine`. Il reçoit un état et une action, rend le nouvel état ou lève `IllegalMoveException` avec un message clair. Le hasard (disque perdu) vient d'un `Random` injecté, ce qui rend les tests reproductibles |
| `ai` | Stratégie de l'IA (`StandardAiStrategy`), selon la table de décision du sujet ; interface `PlayerStyleStore` avec une version neutre (préparation des options du groupe) |
| `mapper` | Transforme l'état complet de la partie en **vue du joueur** : les disques face cachée des autres ne sortent jamais |
| `security` | Filtre JWT |

**Partie.** Statuts `OPEN`, `IN_PROGRESS`, `FINISHED`. Phases d'une manche : placement initial, tour d'action, enchère, défi. Chaque joueur a 4 disques (3 fleurs, 1 crâne) ; la partie se termine quand un joueur réussit 2 défis ou que les autres sont éliminés. Les motifs de disques (`CLASSIC`, `MUERTOS`, `CELTIQUE`) sont choisis ou tirés au hasard à l'arrivée du joueur.

**IA.** Les places d'IA sont définies à la création de la partie. Quand un joueur quitte une partie en cours, une IA prend sa place avec ses disques ; le joueur est marqué `forfeited` et ne peut pas être désigné vainqueur.

**Endpoints** (relevés dans `GameController`, ouverts à tout joueur authentifié sauf `/ping`) :

| Méthode | Chemin | Rôle |
|---|---|---|
| `POST` | `/api/v1/games` | Créer une partie (201) |
| `GET` | `/api/v1/games?status=OPEN` | Lister les parties |
| `GET` | `/api/v1/games/{id}` | Voir une partie (vue du joueur) |
| `POST` | `/api/v1/games/{id}/join` | Rejoindre |
| `POST` | `/api/v1/games/{id}/leave` | Quitter (200, ou 204 si la partie est supprimée) |
| `POST` | `/api/v1/games/{id}/start` | Lancer (créateur, au moins 3 participants) |
| `POST` | `/api/v1/games/{id}/moves` | Jouer un coup : `PLACE_DISC`, `BID`, `PASS`, `REVEAL` |
| `GET` | `/api/v1/games/themes` | Motifs de disques |
| `GET` | `/api/v1/whoami` | Identité lue dans le jeton |
| `GET` | `/ping` | Public |

## 5. Le front-end

Le front-end est une application **Spring Boot** distincte, qui génère des pages web côté serveur et appelle les API des services (`PlayerApiClient` pour le `player-service`, `GameApiClient` pour le `game-service`).

| Page | Rôle |
|---|---|
| Inscription | Pseudo, email, mot de passe et confirmation ; messages d'erreur sous chaque champ |
| Connexion | Email et mot de passe ; message « Email ou mot de passe incorrect » ou message de compte banni |
| Tableau de bord | Page réservée aux joueurs connectés : pseudo, parties ouvertes, mes parties en cours, historique de mes parties terminées, statistiques simples, bouton « Se déconnecter » |
| Salon (Lot 2) | Liste des parties ouvertes réelles, création d'une partie |
| Salle d'attente (Lot 2) | Joueurs présents, lancer ou quitter la partie |
| Table de jeu (Lot 2) | Écran de partie, actions du joueur, bouton « Signaler » près d'un adversaire |
| Administration | Page réservée aux administrateurs : bannir et débannir un joueur |

- **Rafraîchissement** (Lot 2) : le front recharge ses pages lui-même, sans WebSocket. La salle d'attente se recharge toutes les 4 secondes ; la table de jeu toutes les 3 secondes quand ce n'est pas le tour du joueur (pas pendant une animation, un panneau ouvert ou une saisie).
- Les pages protégées passent par un intercepteur d'authentification : un visiteur non connecté est redirigé vers la connexion (test T46) et un joueur ne peut pas ouvrir la page d'administration (test T49).
- **Tableau de bord réel (Lot 2)** : la classe de données simulées du Lot 1 (`MockData`) n'existe plus. Le contrôleur lit les parties dans le `game-service` : parties ouvertes, parties en cours du joueur, parties terminées (date, résultat « Victoire », « Défaite » ou « Abandon », points). Les statistiques (parties jouées, victoires, ratio) sont calculées à partir des parties terminées ; un joueur qui a quitté une partie (`forfeited`) apparaît en « Abandon » et n'est pas compté comme vainqueur. Le classement général arrive au Lot 3 avec le `ladder-service`.
- Le front-end a été testé dans le navigateur (Lot 1 : tests T36 à T51 ; Lot 2 : scénarios L2-55 à L2-60).

## 6. Authentification et autorisations

- **Authentification par JWT** (Spring Security). Le token est obtenu par `POST /api/v1/auth/login` et envoyé ensuite dans l'en-tête `Authorization: Bearer <token>`.
- Le token contient l'email (`sub`), l'identifiant (`id`), les rôles (`roles`), la date d'émission (`iat`) et d'expiration (`exp`). Durée de vie observée : **1 heure** (test T13, scénario L2-50).
- **Deux rôles** : `USER` et `ADMIN`. Un compte administrateur est créé au démarrage du `player-service` à partir de `ADMIN_EMAIL` et `ADMIN_PASSWORD` (test T24).
- **Règle de propriété** : un joueur ne peut lire, modifier ou supprimer que **son propre compte** ; l'administrateur peut agir sur tous les comptes (tests T15 à T17, T21).
- **Accès interdit** : un joueur connecté qui appelle une route réservée à l'administrateur reçoit **403** (tests T20 et T27, scénario L2-47).
- **Bannissement** : un compte banni ne peut plus se connecter (403, « Ce compte a été banni », test T29) et son token précédent est refusé avec un **403** par le `player-service` (test T30). Bannir un joueur marque aussi ses signalements comme traités (Lot 2, scénario L2-48).
- **Le `game-service` vérifie lui-même le jeton** (Lot 2) : un filtre lit l'en-tête `Authorization`, vérifie la signature avec le même `JWT_SECRET` et en tire l'identifiant, l'email et les rôles. Sans jeton, avec un jeton falsifié ou expiré : **401** (scénarios L2-49, L2-50). Seul `/ping` est public.
- **Bannissement** : après avoir vérifié le jeton, le `game-service` interroge le `player-service` (`PlayerServiceAccountChecker`, `GET /api/v1/players/{id}` avec le jeton du joueur). Un joueur banni est refusé tout de suite (403), même si son jeton n'a pas expiré. Si le `player-service` ne répond pas, la requête est refusée (503). Détail dans `docs/lot2/jwt-et-bannissement.md`.

## 7. Endpoints du `player-service` (observés)

| Méthode | Chemin | Accès |
|---|---|---|
| `POST` | `/api/v1/players/register` | public |
| `POST` | `/api/v1/auth/login` | public |
| `GET` | `/api/v1/players` | administrateur |
| `GET` | `/api/v1/players/{id}` | administrateur ou propriétaire |
| `PUT` | `/api/v1/players/{id}` | administrateur ou propriétaire |
| `DELETE` | `/api/v1/players/{id}` | administrateur ou propriétaire |
| `PUT` | `/api/v1/players/{id}/ban?banned=true\|false` | administrateur |
| `POST` | `/api/v1/players/{id}/report` (Lot 2) | joueur connecté |
| `GET` | `/api/v1/reports` (Lot 2) | administrateur |
| `GET` | `/ping` | public |

Signalement : 201 si valide, 400 pour un auto-signalement, 404 pour un joueur inconnu, 409 pour un doublon (scénarios L2-41 à L2-48).

## 8. Choix d'architecture

- **Un service par domaine**, comme le demande le sujet, pour que chaque membre travaille dans son dossier sans conflit.
- **PostgreSQL** pour la persistance exigée par le sujet, avec un volume Docker pour survivre aux redémarrages.
- **JWT sans session côté serveur de l'API** : chaque requête porte son identité, ce qui convient à plusieurs services. Le `game-service` valide le jeton lui-même, sans appeler le `player-service`.
- **Moteur de règles indépendant de Spring** (Lot 2) : testable seul, avec un hasard injecté pour des tests reproductibles.
- **Information cachée côté serveur** (Lot 2) : le serveur ne renvoie jamais les disques face cachée des autres joueurs.
- **Un front-end séparé** qui ne parle qu'aux API : l'interface peut évoluer sans toucher aux services.
- **Docker Compose** pour que n'importe quel membre lance tout le projet avec les mêmes commandes.
- **Secrets hors du code** : les mots de passe et la clé JWT viennent du fichier `.env`, ignoré par Git.

## 9. Organisation du travail (Git)

- `main` : versions livrées, une par lot, avec un tag (`lot1`, puis `lot2`).
- `develop` : intégration.
- `feature/lotX-nom` : une branche par tâche, créée depuis `develop`.
- Aucun envoi direct sur `main` ni sur `develop` : passage par une Pull Request relue par un autre membre.
- Messages de commit du type `feat(player): ...`, `fix(game): ...`, `docs: ...`.

## 10. Qualité et tests

**Lot 1.**
- 51 scénarios fonctionnels, 51 OK (35 sur l'API, 16 sur le front-end) : `docs/PlansDeTests/lot1/Plan_de_tests_Lot1_Complet.xlsx` et `docs/preuves/`.
- 44 tests automatiques (22 `player-service`, 22 front-end), tous verts (captures `TA01` et `TA02`).
- 6 anomalies signalées (A01 à A06), toutes corrigées et retestées.

**Lot 2.**
- **60 scénarios fonctionnels, 60 OK, 0 KO** : `docs/PlansDeTests/lot2/Plan_de_tests_Lot2_Complet.xlsx` et `docs/preuves_lot2/Scenarios/`.
- **240 tests automatiques, 0 échec** : 111 pour le `game-service`, 35 pour le `player-service`, 94 pour le front-end (captures `TA06`, `TA07`, `TA09` ; `TA08` montre les 76 tests du front-end avant l'ajout de 18 tests le 29/11). Lancement : `unset DB_USER DB_PASSWORD JWT_SECRET ADMIN_EMAIL ADMIN_PASSWORD`, puis `./mvnw clean test` dans chaque service.
- Mesures de performance (`TP01` à `TP10`) : aucune requête en échec.
- Aucune anomalie bloquante. Détail dans `docs/descriptif_lot2.pdf` et `docs/rapport_tests_lot2.pdf`.

## 11. Points ouverts

- **Versions de Spring Boot** : `game-service`, `ladder-service` et `market-service` en 4.1.1, `player-service` et `frontend` en 4.1.2 : à harmoniser.
- **Historique et statistiques** : calculés pour l'instant dans le front à partir de la liste des parties du `game-service` ; le `ladder-service` (classement, historique détaillé) les remplacera au Lot 3.
- **Options du groupe** (IA qui apprend, score de suspicion, tournoi) : hors sujet, après le Lot 2 ; seule l'interface `PlayerStyleStore` est préparée.
