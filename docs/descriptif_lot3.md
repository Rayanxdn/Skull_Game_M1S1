# Lot 3 – Descriptif et qualification des tests

Projet Skull – M1 MIAGE, groupe « Projet info M1S1 ».
Qualification et rédaction : Zakraf Rania (tests et documentation). Descriptif fonctionnel et anomalies : Rayane.
Livraison prévue le 11 décembre 2026, remise le **18 décembre 2026** avec l'accord de l'enseignant.
Versions testées : scénarios fonctionnels sur l'étiquette `lot3` (commit 1de7369), le 17/12/2026 ; tests automatiques sur l'étiquette `lot3` puis sur la version finale de `main` (commit 40d5d21), le 18/12/2026.

## 1. Périmètre du lot

Historique persistant et classement (ladder-service), boutique de motifs (market-service), pages du front (Historique avec signalement a posteriori, Classement, Boutique, motifs sur la table), intégration des services, interrupteurs d'options.

Services : player-service (8081), game-service (8082), ladder-service (8083), market-service (8084), frontend (8080), PostgreSQL. Lancement : `docker compose up --build -d`.

## 2. Fonctionnalités livrées

### 2.1 Ladder-service (historique et classement)
- Le game-service envoie le résultat de chaque partie terminée (POST /api/v1/ladder/results). Cette route n'accepte qu'un jeton de service (rôle SERVICE) : un jeton de joueur reçoit 403.
- Enregistrement idempotent par identifiant de partie : un renvoi ne crée pas de doublon.
- Statistiques et classement réservés aux joueurs humains : les IA n'apparaissent jamais.
- Un joueur qui quitte une partie en cours est remplacé par une IA et compte comme perdant.
- GET /api/v1/ladder/ranking?sort=wins|ratio&limit= (défaut 20, borné de 1 à 100), GET /players/{id}/stats, GET /players/{id}/history. Un joueur ne consulte que ses données ; l'administrateur consulte celles de tous. Sans jeton : 401.

### 2.2 Envoi du résultat par le game-service
- Un échec d'envoi ne bloque jamais la partie : la partie est marquée « résultat non envoyé » et un renvoi planifié reprend l'envoi.
- Jeton de service : JWT court (60 s), sujet game-service, rôle SERVICE, nouveau jeton à chaque appel, secret JWT_SECRET partagé par le compose.

### 2.3 Boutique (market-service)
- Catalogue (GET /api/v1/market/themes) et thèmes disponibles pour tous (/themes/available).
- Achat par défi de calcul généré et vérifié côté serveur : POST /themes/{code}/purchase renvoie {challengeId, operation, expiresAt} (expiration 60 s), puis POST /purchases/{challengeId}/answer. Réponses : 200, 422 (mauvaise réponse), 410 (expiré), 404, 403. Un défi ne sert qu'une fois.
- Une fois acheté, le thème est disponible pour tous les joueurs. 30 illustrations SVG culturelles, motifs affichés sur la table.
- Repli : si le market-service est indisponible, le game-service utilise les thèmes de base (CLASSIC, MUERTOS, CELTIQUE) et la partie n'est pas bloquée.

### 2.4 Front
Pages Classement, Historique (bouton « Signaler » après la partie), Boutique ; motifs achetés proposés à la création de partie.

### 2.5 Options facultatives
Les options sont derrière des interrupteurs skull.options.<nom>.enabled, désactivés par défaut, exposés par GET /api/v1/features (shadowAi, tournament). Le jeu ne dépend d'aucune option. Le socle est livré : liste des coups permis (LegalMoves) et simulateur de parties (Simulator), testés.

## 3. Règles de gestion
- Abandon en cours de partie = défaite ; la partie continue avec une IA à la place du joueur.
- Les IA ne sont ni classées ni historisées comme joueurs.
- Aucun ban automatique après un signalement : l'administrateur décide.
- L'identité vient toujours du jeton JWT, jamais du corps de la requête.
- Aucun secret par défaut dans le code : le mot de passe administrateur est fourni par l'environnement.

## 4. Qualification structurelle (tests automatiques)

Commande, sans variable du .env exportée : `env -u DB_USER -u DB_PASSWORD -u JWT_SECRET -u ADMIN_EMAIL -u ADMIN_PASSWORD ./mvnw clean test`, lancée par Rania sur l'étiquette `lot3` (17/12/2026) puis sur la `main` finale, commit 40d5d21 (18/12/2026).

| Service | Étiquette lot3 | main finale | Échecs | Résultat |
|---|---|---|---|---|
| player-service | 35 | 43 | 0 | BUILD SUCCESS |
| game-service | 135 | 157 (1 ignoré) | 0 | BUILD SUCCESS |
| ladder-service | 1 | 1 | 0 | BUILD SUCCESS |
| market-service | 24 | 24 | 0 | BUILD SUCCESS |
| frontend | 99 | 130 | 0 | BUILD SUCCESS |
| **Total** | **294** | **355** | **0** | |

Captures : `docs/preuves_lot3/TA01_tests_auto_5_services_main_lot3.png` (étiquette lot3) et `docs/preuves_lot3/TA02_tests_auto_5_services_main_finale.png` (main finale). Limite : le ladder-service n'a qu'un test automatique ; sa qualification repose surtout sur les scénarios fonctionnels.

## 5. Qualification fonctionnelle (scénarios joués sous Docker le 17/12/2026 par Rania, sur l'étiquette lot3)

Boîte noire : API avec curl (jeton de service fabriqué sans jamais afficher le secret) et navigateur pour le front. Détail, remarques et résultats : `docs/PlansDeTests/lot3/Plan_de_tests_Lot3_Complet.xlsx`. Captures dans `docs/preuves_lot3/`.

| N° | Scénario | Attendu | Obtenu (Rania) | Capture |
|---|---|---|---|---|
| L3-01 | Inscription | 201 | OK | L3-01_inscription_ok |
| L3-02 | Connexion | 200 + jeton | OK | L3-02_connexion_ok |
| L3-03 | Créer une partie (4 places, 2 IA) | 201, OPEN | OK | L3-03_creation_partie_201 |
| L3-04 | Lancer la partie | 200, IN_PROGRESS | OK | L3-04_lancer_partie_200 |
| L3-05 | Quitter en cours | partie terminée | OK | L3-05_quitter_en_cours |
| L3-06 | Historique du joueur | 1 partie, défaite | OK (mot « abandon » non affiché) | L3-06_historique_defaite_abandon |
| L3-07 | Statistiques | 1 partie, 0 victoire, 1 défaite | OK | L3-07_statistiques_1_defaite |
| L3-08 | Classement par victoires et par ratio | joueur présent, pas d'IA | OK | L3-08_classement_sans_ia, L3-08b_classement_tri_ratio |
| L3-09 | Classement sans jeton | 401 | 401 | L3-09_L3-10_L3-12_api_401_403_themes |
| L3-10 | Résultat avec un jeton joueur | 403 | 403 | (même capture) |
| L3-11 | Résultat avec un corps incomplet | 400 | 400 (corps illisible : 400 aussi) | L3-11_resultat_incomplet_400 |
| L3-12 | Thèmes disponibles | thèmes de base | thèmes de base + thèmes débloqués | (capture L3-09) |
| L3-13 | Achat d'un thème | 201 + défi | 201, « 30 x 4 » | L3-13_achat_theme_201 |
| L3-14 | Achat d'un thème inconnu | 404 | 404 | L3-14_theme_inconnu_404 |
| L3-X1 | Bonne réponse au défi | 200, thème disponible pour tous | 200, ZELLIGE ajouté | L3-X1_bonne_reponse_theme_dispo |
| L3-X2 | Mauvaise réponse | 422 | 422 | L3-X2_mauvaise_reponse_422 |
| L3-X3 | Défi expiré | 410 | 410 | L3-X3_defi_expire_410 |
| L3-X4 | Market arrêté | thèmes de base seulement | Classique, Muertos, Celtique | L3-X4_market_arrete_themes_base |
| L3-X5 | Ladder arrêté | partie terminée, renvoi ensuite | **non rejoué à la main** | – |
| L3-X6 | Signalement (par l'API) | signalement créé | 201, statut OPEN | L3-X6_signalement_api_201 |

Bilan : 21 scénarios OK, 1 non rejoué (L3-X5).

## 6. Anomalies trouvées, corrigées et retestées

| N° | Anomalie | Cause | Correction | Retest |
|---|---|---|---|---|
| A1 | Le joueur qui quitte une partie n'apparaissait pas dans l'historique ni le classement | le siège repris par l'IA était envoyé au ladder comme une IA, sans identifiant | l'envoi garde l'identité du joueur parti | L3-06 et L3-07 conformes (Rania) |
| A2 | POST /ladder/results avec un corps incomplet renvoyait 500 | exception de lecture du corps non traitée | gestionnaire dédié : 400 ; erreurs inattendues journalisées | L3-11 : 400 (corps incomplet et corps illisible) ; L3-10 : 403 (Rania) |
| A3 | Mot de passe administrateur par défaut dans le code | valeur de repli dans application.properties | supprimé : fourni par l'environnement | tests des 5 services verts |
| A4 | Tri du classement par ratio inversé | double inversion du comparateur | comparateur corrigé | L3-08b : TestA (1.0) en tête (Rania) |
| A5 | Version de springdoc incompatible dans le ladder | Spring Boot 4 demande la version 3.0.0 | version 3.0.0 | export OpenAPI des 4 services présent dans docs/openapi/ |
| A6 | Deux générateurs de jeton de service | duplication entre branches | un seul ServiceTokenFactory | 135 tests du game-service verts |

## 7. Limites et points restants

- **Ladder arrêté (L3-X5)** : non rejoué à la main. Le comportement (échec sans blocage, renvoi) est couvert par les tests automatiques du game-service.
- **Bouton « Signaler » de l'historique** : le signalement a été testé par l'API ; le clic depuis l'écran n'a pas été rejoué (il demande une partie avec un autre joueur humain).
- **Options (/features, shadowAi, tournament, Mon compte, accueil, tutoriel)** : fusionnées après les scénarios ; couvertes par de nouveaux tests automatiques mais non rejouées à la main.
- **Version finale** : les 22 scénarios n'ont pas été rejoués sur la `main` finale (40d5d21), seulement les tests automatiques.
- **Ladder-service** : un seul test automatique.
- **Historique** : la défaite est affichée mais pas le motif « abandon ».
- **Classement** : le ratio s'affiche avec beaucoup de décimales (cosmétique).
- **Ordre des contrôles** : sur POST /ladder/results, un corps incomplet est refusé en 400 avant le contrôle du rôle ; avec un corps complet et un jeton joueur, la réponse est bien 403.
- **Documentation** : l'OpenAPI annonce 200 pour le signalement alors que l'API répond 201.
- **Jetons** : un jeton joueur dure 1 heure ; un joueur banni garde un jeton valide jusqu'à son expiration (limite déjà documentée au Lot 2).
- **Mot de passe administrateur par défaut (A3)** : corrigé d'après le descriptif de Rayane ; non revérifié dans le code par Rania.

## 8. Documentation de l'API

Spécifications OpenAPI des quatre services exportées dans `docs/openapi/`.
