# Skull Game – M1 MIAGE

Application web du jeu de cartes Skull, basée sur des services REST (Spring Boot).

## Services

| Service | Rôle | Port hôte |
|---|---|---|
| player-service | Utilisateurs, inscription, connexion, bannissement, signalements | 8081 |
| game-service | Parties, règles du jeu, IA | 8082 |
| ladder-service | Historique et classement | 8083 |
| market-service | Marketplace d'apparences | 8084 |
| frontend | Interface web (Thymeleaf), client des services | 8080 |
| db (PostgreSQL) | Persistance | 5432 |

## Prérequis

Java 21, Docker + Docker Compose, Git.

## Lancer tout le projet

    cp .env.example .env
    docker compose up --build -d
    curl http://localhost:8081/ping
    curl http://localhost:8082/ping

Le front est ensuite sur http://localhost:8080.

## Documentation de l'API (Swagger)

| Service | Adresse |
|---|---|
| player-service | http://localhost:8081/swagger-ui/index.html |
| game-service | http://localhost:8082/swagger-ui/index.html |

Les routes protégées demandent un jeton : se connecter avec `POST /api/v1/auth/login` (player-service), puis cliquer sur « Authorize » dans Swagger et coller le jeton. Le game-service vérifie lui-même le jeton (même `JWT_SECRET` que le player-service). Seul `/ping` est public.

## Développer un seul service

    docker compose up -d db
    cd player-service      # ou game-service
    ./mvnw spring-boot:run

En local, chaque service écoute sur son port (8081 à 8084).

## Lancer les tests

Dans chaque service (`player-service`, `game-service`, `frontend`), sans les variables du fichier `.env` exportées dans le terminal :

    unset DB_USER DB_PASSWORD JWT_SECRET ADMIN_EMAIL ADMIN_PASSWORD
    ./mvnw clean test

Le `clean` évite un conflit entre deux moteurs de jeu causé par un ancien dossier `target/`.

## Documentation du projet

- `docs/architecture.md` : architecture et choix de conception
- `docs/descriptif_lot1.pdf`, `docs/descriptif_lot2.pdf` : descriptif et qualification de chaque lot
- `docs/rapport_tests_lot2.pdf` : rapport de tests du lot 2
- `docs/PlansDeTests/` : plans de tests (Excel) des lots 1 et 2
- `docs/preuves/`, `docs/preuves_lot2/` : captures de preuve des tests

## Workflow Git

- `main` : versions livrées (une par lot, avec un tag)
- `develop` : intégration
- `feature/lotX-nom` : une branche par tâche, créée depuis `develop`
- Jamais de push direct sur `main` ni `develop` : Pull Request relue par un autre membre
- Commits : `feat(player): ...`, `fix(game): ...`, `docs: ...`

## Conventions

- Package de base : `fr.miage.skull.<service>`
- Découpage MVC : controller / service / repository / model / dto
- Utiliser `./mvnw` et non `mvn`
- Ne jamais commiter `.env`

## Front-end

Application Spring Boot + Thymeleaf (dossier `frontend/`). Elle appelle le `player-service` et le `game-service` côté serveur ;
le JWT est gardé dans la session serveur (cookie HttpOnly), jamais envoyé au navigateur.

    docker compose up --build -d      # front sur http://localhost:8080

Plusieurs instances (plusieurs joueurs) : lancer le front sur d'autres ports, par exemple

    cd frontend
    SERVER_PORT=8090 PLAYER_API_URL=http://localhost:8081 GAME_API_URL=http://localhost:8082 ./mvnw spring-boot:run

Chaque instance a son propre cookie de session (`SKULLSESSION-<port>`).
Le tableau de bord lit les parties du game-service (ouvertes, en cours, terminées) et calcule l'historique et des statistiques simples ; le classement général arrive avec le ladder-service (lot 3).
Compte admin : variables `ADMIN_EMAIL` / `ADMIN_PASSWORD` du `.env`.
