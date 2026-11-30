# Lot 2 – Rapport de tests

Projet : Skull (M1 MIAGE, groupe « Projet info M1S1 »).
Rédaction : Rania Zakraf (rôle 6, tests et documentation). Version du 29/11/2026.

## 1. Objet du rapport

Ce rapport rend compte des tests du lot 2 (jeu, IA, signalements, front-end du salon et de la table) : ce qui a été testé, comment, avec quel résultat et ce que les tests ne couvrent pas. Le descriptif du lot est dans `docs/descriptif_lot2.pdf`.

## 2. Bilan

| Campagne | Périmètre | Résultat | Preuves |
|---|---|---|---|
| Fonctionnelle (boîte noire) | 60 scénarios, API et navigateur | 60 OK, 0 KO, 0 bloqué | `docs/preuves_lot2/Scenarios/` et plan Excel |
| Structurelle (automatique) | `game-service`, `player-service`, `frontend` | 240 tests, 0 échec | `TA06`, `TA07`, `TA09` |
| Tests unitaires de service | `GameServiceTest` (Mockito) | 32 tests, dont 31 montrés par la capture | `TU01` |
| Performance | lecture, connexion, inscription, montée en charge | 0 requête en échec | `TP01` à `TP10` |

**Aucune anomalie bloquante.** Aucune issue GitHub n'a été ouverte ; quatre observations sont consignées dans le descriptif (section 6).

## 3. Environnement et méthode

- Application lancée avec `docker compose up --build -d` : PostgreSQL, `player-service` (8081), `game-service` (8082), `ladder-service` (8083), `market-service` (8084) et front-end (8080).
- Code testé : celui de `develop`, dont la dernière fusion de fonctionnalité date du 26/11/2026.
- Testeuse : Rania Zakraf. Comptes de test créés pour l'occasion (TestA, TestB et un compte administrateur) ; les mots de passe et les jetons n'apparaissent ni dans le dépôt ni dans les captures.
- Dates : tests fonctionnels les 27 et 28/11/2026, tests automatiques : voir les captures `TA06`, `TA07` et `TA09` (`TA08` : état du front-end avant l'ajout de 18 tests le 29/11), mesures de performance relevées le 20/11/2026.

**Qualification fonctionnelle.** Chaque scénario est une ligne du plan `docs/PlansDeTests/lot2/Plan_de_tests_Lot2_Complet.xlsx` : action, résultat attendu, code HTTP attendu, résultat obtenu, code obtenu, statut, testeur, date, remarques, nom de la capture. L'API est testée avec `curl`, le front avec le navigateur. Les parties longues (L2-25, L2-33, L2-34, L2-35, L2-60) ont été amenées par de petits scripts Python qui envoient les coups à l'API. L2-38 et L2-39 sont prouvés par des tests automatiques.

**Qualification structurelle.** `./mvnw clean test` dans chaque service, sans les variables du fichier `.env` exportées (`unset DB_USER DB_PASSWORD JWT_SECRET ADMIN_EMAIL ADMIN_PASSWORD`). Le `clean` évite un conflit entre `StubGameEngine` et `SkullGameEngine` causé par un ancien dossier `target/`.

| Service | Tests | Échecs | Preuve |
|---|---|---|---|
| `game-service` | 111 | 0 | `TA06` |
| `player-service` | 35 | 0 | `TA07` |
| `frontend` | 94 | 0 | `TA09` |
| **Total** | **240** | **0** | |

## 4. Ce que les tests couvrent

- **Parties** : création, consultation, rejoindre, quitter (avant et pendant la partie), lancement (L2-01 à L2-20).
- **Règles** : tour de jeu, joueur sans disque, enchères dont l'enchère maximale, défi réussi et raté, élimination, victoire, partie à trois (L2-21 à L2-35).
- **Information cachée** et **IA** : vue sans disques adverses, jeu de l'IA, partie d'IA seules avec tirage fixé, remplacement par une IA (L2-36 à L2-40).
- **Signalement** : cas valides et refusés (201, 400, 404, 409), liste réservée à l'administrateur, bannissement (L2-41 à L2-48).
- **Sécurité** : 401 sans jeton, avec jeton falsifié ou expiré, `/ping` public, Swagger, joueur banni refusé même avec un jeton valide (L2-49 à L2-53).
- **Persistance** après redémarrage des conteneurs (L2-54) et **front-end** : salon, création, salle d'attente, table, bouton Signaler, parcours à plusieurs joueurs (L2-55 à L2-60).

## 5. Corrections et retests pendant la campagne

| Cas | Ce qui s'est passé | Suite donnée |
|---|---|---|
| L2-25 | le plan citait le coup `BID` ; le coup à tester est `PLACE_DISC` sans disque en main | plan corrigé, scénario rejoué : 400 avec le message « Vous n'avez plus de disque en main » |
| Noms de coups | le plan, écrit avant le code, citait `PLACE`, `FLIP`, `WITHDRAW` ; l'API utilise `PLACE_DISC`, `REVEAL`, `PASS` | requêtes réellement envoyées avec les noms de l'API ; libellés du plan à aligner |
| Jetons de test | un jeton de test dure 1 heure : après une pause, une requête a renvoyé un 401 inattendu | nouveau jeton, requêtes rejouées ; le cas « jeton expiré » de L2-50 est capturé volontairement avec un jeton de plus d'une heure |
| L2-54 | première série du 27/11 sur les parties [6, 5, 2] ; la partie n° 6 avait été supprimée depuis | test refait le 28/11 avec [10, 9, 5, 2] ; la capture « après redémarrage » n'a pas été conservée, le résultat a été relevé dans le terminal |
| L2-60 | le plan parlait de trois navigateurs | joué avec deux joueurs humains (TestA, TestB) et une IA ; indiqué dans les remarques du plan |

## 6. Ce que les tests ne couvrent pas

- **Joueur banni et jeton valide** : le `game-service` vérifie le compte auprès du `player-service` à chaque requête authentifiée (`PlayerServiceAccountChecker`). Un joueur banni est refusé (403) même avec un jeton non expiré ; si le `player-service` ne répond pas, la requête est refusée (503). Prouvé par `JwtAuthFilterAccountTest`, `PlayerServiceAccountCheckerTest` et le scénario L2-53 rejoué.
- **Information cachée côté IA** : L2-38 prouve que la vue donnée aux joueurs ne contient jamais les disques cachés ; il ne prouve pas directement l'entrée de la stratégie de l'IA.
- **Forfait** : le marquage `forfeited` d'un joueur qui quitte en cours de partie, et son affichage « Abandon » dans l'historique du tableau de bord, n'ont pas de scénario dédié ; le classement général relève du lot 3.
- **Historique du tableau de bord** : le scénario L2-55 vérifie la liste des parties ouvertes ; l'historique et les statistiques calculés à partir des parties terminées n'ont pas de scénario dédié.
- **Rafraîchissement du front** : la table se recharge toutes les 3 secondes seulement quand ce n'est pas le tour du joueur ; la fenêtre de TestB de L2-60, restée sur « À toi de jouer » parce que ses coups étaient envoyés par un script, ne s'est donc pas mise à jour avant rechargement manuel. Cause identifiée dans le code, pas d'anomalie ; un deuxième onglet du même joueur resterait de même à rafraîchir à la main.
- **Performance** : mesures relevées le 20/11/2026, avant la fusion complète du lot ; elles portent surtout sur le `player-service`, le front-end et les routes `/ping` et `/whoami`, sur un ordinateur portable avec tous les services sur la même machine. Aucun test de charge sur les routes de jeu.
- **Joueur inactif** : pas de délai par tour au lot 2, donc pas de test.
- **`ladder-service` et `market-service`** : seulement le test de démarrage, leurs fonctions sont prévues au lot 3.

## 7. Reproduire les tests

1. Lancer l'application : `docker compose up --build -d`.
2. Documentation de l'API : `http://localhost:8082/swagger-ui/index.html`.
3. Tests automatiques, dans chaque service : `unset DB_USER DB_PASSWORD JWT_SECRET ADMIN_EMAIL ADMIN_PASSWORD`, puis `./mvnw clean test`.
4. Scénarios : suivre les lignes du plan Excel ; les captures attendues portent le nom indiqué dans la dernière colonne.
5. Redémarrage : `docker compose down` puis `docker compose up -d`, **sans** `-v`, pour conserver le volume de la base.
