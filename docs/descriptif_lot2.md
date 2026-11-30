# Lot 2 – Descriptif et qualification des tests

Projet : Skull (M1 MIAGE, groupe « Projet info M1S1 »).
Rédaction du descriptif et des tests : Rania Zakraf (rôle 6).
Version du 30/11/2026.

## 1. Descriptif fonctionnel du lot

Le lot 2 ajoute le **jeu lui-même** : le `game-service` (parties, règles, IA), les signalements de joueurs et les écrans du salon et de la table.

**Contenu du lot (d'après le sujet)**
- **Parties** : création, liste des parties ouvertes, consultation, rejoindre, quitter, lancer (statuts `OPEN`, `IN_PROGRESS`, `FINISHED`).
- **Moteur de règles** : code Java pur, sans Spring, avec un générateur aléatoire injecté ; coups interdits refusés avec un message clair (`IllegalMoveException`).
- **IA** : joueur artificiel selon la table de décision du sujet ; remplacement d'un joueur qui quitte en cours de partie.
- **Information cachée** : un joueur ne voit jamais les disques face cachée des autres.
- **Signalements** : `POST /api/v1/players/{id}/report` et `GET /api/v1/reports` (administrateur) ; le bannissement marque les signalements du joueur comme traités.
- **Sécurité** : le `game-service` vérifie lui-même le jeton JWT (même `JWT_SECRET` que le `player-service`).
- **Front-end** : salon, création de partie, salle d'attente, table de jeu, bouton Signaler ; le tableau de bord lit les parties réelles (ouvertes, en cours, terminées) et en tire un historique et des statistiques simples.

**Endpoints du game-service** (relevés dans `GameController` et dans le Swagger, `http://localhost:8082/swagger-ui/index.html`)

| Méthode | Route | Rôle | Succès |
|---|---|---|---|
| POST | `/api/v1/games` | Créer une partie | 201 |
| GET | `/api/v1/games?status=OPEN` | Lister les parties | 200 |
| GET | `/api/v1/games/{id}` | Voir une partie (vue du joueur) | 200 |
| POST | `/api/v1/games/{id}/join` | Rejoindre | 200 |
| POST | `/api/v1/games/{id}/leave` | Quitter | 200, ou 204 si la partie est supprimée |
| POST | `/api/v1/games/{id}/start` | Lancer | 200 |
| POST | `/api/v1/games/{id}/moves` | Jouer un coup | 200 |
| GET | `/api/v1/games/themes` | Lister les motifs de disques (`CLASSIC`, `MUERTOS`, `CELTIQUE`) | 200 |
| GET | `/api/v1/whoami` | Identité du joueur lue dans le jeton | 200 |
| GET | `/ping` | Réponse de vie, publique | 200 |

Types de coups (`MoveRequest.type`) : `PLACE_DISC`, `BID`, `PASS`, `REVEAL`.

**Codes d'erreur** (relevés dans `GlobalExceptionHandler` et vérifiés par les scénarios) : 400 pour un coup interdit ou un paramètre invalide, 401 pour un jeton absent, invalide ou expiré, 403 pour un accès refusé, 404 pour une ressource introuvable, 409 pour un état incompatible (partie pleine ou déjà lancée, doublon de signalement), 500 pour une erreur inattendue.

**Qui a fait quoi** : Maxime (parties, `game-service`), Rayane (IA, JWT, migration Spring Boot 4.1.2), Eric (signalements et administration), Kamilia (moteur de règles, vue de la partie, front-end), Rania (tests et documentation). Un sixième membre, Jean-Marc, a quitté le projet ; le moteur de règles a donc été repris en totalité par Kamilia.

## 2. Qualification du lot

### Qualification fonctionnelle (boîte noire)

Les scénarios sont joués de l'extérieur sur l'application lancée avec `docker compose up --build -d` : requêtes HTTP avec `curl` pour l'API, navigateur pour le front. Le plan contient **60 scénarios** (L2-01 à L2-60).

| Domaine | Scénarios | Nombre |
|---|---|---|
| Création | L2-01 à L2-04 | 4 |
| Consultation | L2-05 à L2-07 | 3 |
| Rejoindre | L2-08 à L2-13 | 6 |
| Quitter | L2-14 à L2-17 | 4 |
| Lancement | L2-18 à L2-20 | 3 |
| Tour de jeu | L2-21 à L2-24 | 4 |
| Enchères | L2-25 à L2-29 | 5 |
| Défi | L2-30 à L2-32 | 3 |
| Fin de partie | L2-33 à L2-35 | 3 |
| Information cachée | L2-36 | 1 |
| IA | L2-37 à L2-40 | 4 |
| Signalement | L2-41 à L2-48 | 8 |
| Sécurité | L2-49 à L2-53 | 5 |
| Persistance | L2-54 | 1 |
| Front-end | L2-55 à L2-60 | 6 |

**Résultat : 60 scénarios exécutés, 60 OK, 0 KO, 0 bloqué** (27 et 28/11/2026, testeuse : Rania Zakraf).

Précisions de méthode :
- Les cas qui demandent une longue partie (L2-25, L2-33, L2-34, L2-35, L2-60) ont été amenés par de petits scripts Python d'aide au jeu qui envoient les coups à l'API. Les requêtes jouées restent celles du plan.
- L2-38 et L2-39 sont prouvés par des **tests automatiques** (pas de requête HTTP) : `GameMapperViewTest`, `GameApiIntegrationTest`, `SkullGameEngineTest`, `StandardAiStrategyTest`.
- L2-60 a été joué avec **deux joueurs humains (TestA, TestB) et une IA**, et non avec trois navigateurs humains.

### Qualification structurelle (tests automatiques)

Les tests sont lancés avec `./mvnw clean test`, dans chaque service, **sans les variables du fichier `.env` exportées** (`unset DB_USER DB_PASSWORD JWT_SECRET ADMIN_EMAIL ADMIN_PASSWORD`). Le `clean` évite un conflit de deux moteurs (`StubGameEngine` et `SkullGameEngine`) causé par un ancien dossier `target/`.

| Service | Tests | Échecs | Preuve |
|---|---|---|---|
| `game-service` | 111 | 0 | `TA06` |
| `player-service` | 35 | 0 | `TA07` |
| `frontend` | 94 | 0 | `TA09` |
| **Total** | **240** | **0** | |

Le front-end comptait 76 tests le 28/11 (capture `TA08`) ; 18 tests unitaires ont été ajoutés le 29/11 (`GameViewsTest` et `GameErrorsTest`, 94 tests, capture `TA09`). Détail complémentaire : `GameServiceTest` contient des tests unitaires Mockito (repository, moteur et mapper simulés). La capture `TU01` en montre 31 ; le fichier en compte 35 : 32 après l'ajout d'un membre du groupe, plus 3 tests ajoutés le 30/11 sur le vainqueur d'une partie (humain, IA d'un joueur parti, autre IA).

## 3. Plan de tests

Le détail de chaque scénario (action, résultat attendu, code HTTP attendu, résultat obtenu, code obtenu, statut, testeur, date, remarques et nom des captures) est dans `docs/PlansDeTests/lot2/Plan_de_tests_Lot2_Complet.xlsx`. La feuille « Synthèse » compte automatiquement les statuts.

## 4. Environnement de test

- Application lancée avec Docker Compose (PostgreSQL, quatre services, front-end).
- Tests automatiques : Java 21, Spring Boot 4.1.x, JUnit 5, Mockito.
- Les jetons et mots de passe ne sont jamais enregistrés dans le dépôt ni visibles dans les captures.
- Preuves : `docs/preuves_lot2/` (`TA` pour les tests automatiques, `TU` pour les tests unitaires, `TP` pour la performance) et `docs/preuves_lot2/Scenarios/` pour les scénarios (un nom de capture par scénario, de la forme `L2-xx_description_code.png`).

## 5. Résultats

**Fonctionnel : 60 OK sur 60.** Faits marquants relevés pendant l'exécution :
- Rejoindre une partie où l'on est déjà inscrit renvoie 200 sans doublon (L2-11) ; rejoindre une partie pleine ou déjà lancée renvoie 409 (L2-09, L2-10).
- Le dernier humain qui quitte supprime la partie (204, L2-15) ; le créateur qui quitte est remplacé (L2-16) ; un joueur qui quitte en cours de partie est remplacé par une IA (L2-17, L2-40).
- Un joueur sans disque en main doit enchérir : poser un disque renvoie 400 (L2-25).
- Un défi raté coûte un disque, l'élimination intervient au quatrième disque perdu et la partie continue (L2-32, L2-34) ; deux défis réussis terminent la partie (L2-33, L2-35).
- Les disques des autres joueurs ne figurent jamais dans la vue (L2-36, L2-38).
- Signalement : valide 201, auto-signalement 400, joueur inconnu 404, doublon 409, liste réservée à l'administrateur (403 pour un joueur) ; le bannissement marque les signalements comme traités (L2-41 à L2-48).
- Les données survivent à un redémarrage des conteneurs sans effacement du volume (L2-54).

**Performance.** Tests réalisés avec `ab` (ApacheBench) sur l'application lancée avec Docker Compose (`docs/preuves_lot2/TestPerf/`, TP01 à TP10, relevés le 20/11/2026). **Aucune requête en échec dans aucun test.**

| Test | Charge | Résultat |
|---|---|---|
| TP01 `/ping` des 4 services | 10 000 req, 50 simultanées | environ 5 400 req/s, médiane 9 ms, 99 % sous 14 ms |
| TP02 lecture d'un joueur (avec JWT) | 10 000 req, 50 simultanées | 5 442 req/s, médiane 9 ms, 99 % sous 20 ms |
| TP03 `/whoami` du `game-service` (avec JWT) | 10 000 req, 50 simultanées | 5 238 req/s, médiane 9 ms, 99 % sous 17 ms |
| TP04 page de connexion du front | 5 000 req, 50 simultanées | 5 408 req/s, médiane 9 ms, 99 % sous 20 ms |
| TP05 connexion (BCrypt) | 1 000 req, 50 simultanées | 136 req/s, médiane 364 ms, 99 % sous 669 ms |
| TP06 inscription | 200 req (10 simult.) puis 500 req (50 simult.) | 201 obtenu 700 fois sur 700 ; 128 puis 131 req/s ; médiane 74 puis 373 ms |
| TP07 montée en charge, lecture | 1, 10, 50, 100, 200 simultanées | 953 à 5 500 req/s ; médiane de 1 ms à 37 ms ; 99 % sous 65 ms à 200 simultanées |
| TP08 montée en charge, connexion | 1, 10, 50, 100 simultanées | 18 à 136 req/s ; médiane de 55 ms à 727 ms ; 99 % à 1 395 ms à 100 simultanées |
| TP09 ressources sous charge | connexion puis lecture | `player-service` jusqu'à environ 810 Mo de mémoire ; autres services stables à 430–510 Mo |
| TP10 après les tests | — | tous les services « Up », 0 exception dans les logs, `/ping` OK sur les 4 services |

Lecture : les routes de lecture tiennent plus de 5 000 requêtes par seconde et le temps de réponse n'augmente que de façon proportionnelle au nombre de requêtes simultanées. Les routes de connexion et d'inscription sont limitées à environ 130 requêtes par seconde : c'est le coût volontaire du hachage BCrypt, pas un défaut de l'application. Les mesures ont été faites sur un ordinateur portable, tous les services sur la même machine ; elles donnent un ordre de grandeur et non une garantie de production.

## 6. Anomalies et observations

**Aucune anomalie bloquante n'a été trouvée** : aucune issue GitHub n'a été ouverte à ce titre. Observations :
- **Nom trompeur de `targetPlayerId`.** Dans `MoveRequest`, ce champ attend l'identifiant du **participant** (le siège), pas l'identifiant du joueur. Le nom prête à confusion. Pas de correction demandée pour ce lot.
- **Rafraîchissement de la table.** Pendant L2-60, la fenêtre de TestB n'a pas affiché la fin de partie avant rechargement. La lecture du code (`game.html`) l'explique : la table se recharge toutes les 3 secondes uniquement quand ce n'est pas le tour du joueur (et pas pendant une animation, un panneau ouvert ou une saisie). La fenêtre de TestB affichait « À toi de jouer » alors que ses coups avaient été envoyés par le script d'aide au jeu, donc elle ne se rechargeait pas. Comportement voulu, pas d'anomalie : un joueur qui joue lui-même depuis sa fenêtre voit sa page se mettre à jour.
- **Écart plan et code.** Le plan, écrit avant le code, citait des noms provisoires de coups (`PLACE`, `FLIP`, `WITHDRAW`) ; les noms réels de l'API sont `PLACE_DISC`, `REVEAL` et `PASS`. Les requêtes réellement envoyées pendant les tests utilisent les noms réels.

## 7. Limites et suites

- **Joueur banni et jeton valide (corrigé).** Le `game-service` interroge le `player-service` à chaque requête authentifiée (`PlayerServiceAccountChecker`) : un joueur banni est refusé (403) tout de suite, même avec un jeton encore valide. Si le `player-service` est injoignable, la requête est refusée (503) par prudence. Contrepartie : une dépendance entre les deux services et un appel supplémentaire par requête (voir `docs/lot2/jwt-et-bannissement.md`, scénario L2-53).
- **Versions de Spring Boot.** `player-service` et `frontend` sont en 4.1.2, `game-service`, `ladder-service` et `market-service` en 4.1.1 : écart mineur à harmoniser.
- **Règle « Quitter une partie ».** Dans le sujet (§5.2), la phrase sur le cas d'une partie non lancée est coupée après « alors une ». Le comportement implémenté et testé est : le dernier humain qui quitte supprime la partie (L2-15), le créateur qui quitte est remplacé (L2-16) ; en cours de partie, une IA prend la place du joueur (L2-17). Conformément au sujet (« automatiquement considéré comme perdant »), le `game-service` marque alors le joueur comme déclaré forfait (`forfeited` à vrai) : il ne peut pas être désigné vainqueur, même si l'IA qui le remplace gagne la partie (information donnée par Maxime, responsable du `game-service`). Le tableau de bord du front affiche ce cas comme « Abandon » et ne le compte pas comme victoire (lecture du code de `DashboardController`). Ni le marquage ni cet affichage n'ont de scénario dédié dans le plan du lot 2 ; en revanche, le fait qu'un joueur parti ne soit jamais désigné vainqueur est couvert par des tests unitaires de `GameServiceTest` (ajoutés le 30/11). Le classement général relève du lot 3.
- **Information cachée côté IA.** Les tests L2-38 prouvent que la vue donnée aux joueurs ne contient jamais les disques cachés ; ils ne prouvent pas directement l'entrée de la stratégie de l'IA.
- **L2-54 et L2-50.** La capture « après redémarrage » de L2-54 n'a pas été conservée (le résultat a été relevé dans le terminal) ; le cas « jeton expiré » de L2-50 a été capturé avec un jeton de plus d'une heure.
- **Document du lot 1.** `descriptif_lot1.pdf` cite encore l'ancien emplacement du plan de tests du lot 1 (`docs/`) ; le plan est maintenant dans `docs/PlansDeTests/lot1/`.

- **Options du groupe (hors sujet).** Le groupe a choisi trois options facultatives : A (une IA qui apprend le style de chaque adversaire), B (un score de suspicion pour prioriser les signalements), C (un tournoi automatique). Elles commencent après la fusion du lot 2 et ne font pas partie de sa livraison ni de sa qualification : le jeu du sujet fonctionne sans elles. Seule une préparation figure dans le code du lot 2 : l'interface `PlayerStyleStore` (avec une version neutre testée par `NoOpPlayerStyleStoreTest`).
- **Bouton Signaler.** D'après le code du front (`GameTable`), il est proposé près des autres joueurs humains uniquement : jamais près d'une IA ni de soi-même, et seulement tant que la partie n'est pas terminée. Signaler depuis l'historique après une partie est prévu au lot 3.
- **Joueur inactif.** Il n'y a pas de délai par tour au lot 2 : un joueur qui ne joue pas bloque la table tant qu'il ne quitte pas la partie. Une IA pourrait reprendre la main après un délai (suite possible).
