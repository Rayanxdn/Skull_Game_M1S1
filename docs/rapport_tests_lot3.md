# Lot 3 – Rapport de tests

Projet : Skull (M1 MIAGE, groupe « Projet info M1S1 »).
Rédaction : Rania Zakraf (rôle 6, tests et documentation). Version du 17/12/2026.

## 1. Objet du rapport

Ce rapport rend compte des tests du lot 3 (classement et historique, boutique de motifs, envoi du résultat de partie, pages du front) : ce qui a été testé, comment, avec quel résultat et ce que les tests ne couvrent pas. Le descriptif du lot est dans `docs/descriptif_lot3.pdf`.

## 2. Bilan

| Campagne | Périmètre | Résultat | Preuves |
|---|---|---|---|
| Fonctionnelle (boîte noire) | 22 scénarios, API et navigateur | 21 OK, 0 KO, 1 non rejoué | `docs/preuves_lot3/` et plan Excel |
| Structurelle (automatique) | 5 services, rejoués sur la version finale de `main` | **355 tests, 0 échec** (294 sur l'étiquette `lot3`) | `TA01` et `TA02` |

**Aucune anomalie bloquante** sur les versions testées. Les anomalies rencontrées pendant l'intégration sont toutes corrigées ou notées comme limites (section 5).

## 3. Environnement et méthode

- Scénarios fonctionnels : version de l'étiquette `lot3` (commit 1de7369), reconstruite avec `docker compose up --build -d` : PostgreSQL, `player-service` (8081), `game-service` (8082), `ladder-service` (8083), `market-service` (8084) et front-end (8080).
- Testeuse : Rania Zakraf, le 17/12/2026. Comptes de test créés pour l'occasion (Lot3Final, lot3second, plus TestA, TestB, Lot3a, Lot3b déjà présents). Les mots de passe et les jetons n'apparaissent ni dans le dépôt ni dans les captures.
- Tests automatiques : rejoués deux fois, sur l'étiquette `lot3` (1de7369, le 17/12) puis sur la version finale de `main` (40d5d21, fusion de la PR n° 71, le 18/12), qui ajoute les options (tournoi, IA « Joueur de l'ombre », « Mon compte », accueil, tutoriel) et des finitions.

**Qualification fonctionnelle.** Chaque scénario est une ligne du plan `docs/PlansDeTests/lot3/Plan_de_tests_Lot3_Complet.xlsx` : action, résultat attendu, code attendu, résultat obtenu, code obtenu, statut, testeur, date, remarques. Les 14 premiers scénarios (L3-01 à L3-14) sont ceux du descriptif ; six scénarios ont été ajoutés (L3-X1 à L3-X6) : bonne réponse, mauvaise réponse, défi expiré, market arrêté, ladder arrêté, signalement. L'API est testée avec `curl` ; pour l'écriture des résultats, un jeton de service est fabriqué par un petit script à partir du secret du `.env`, sans jamais afficher ni le secret ni le jeton. Le front est testé dans le navigateur. Une capture par scénario est rangée dans `docs/preuves_lot3/`.

**Qualification structurelle.** `./mvnw clean test` dans chaque service, sans les variables du `.env` exportées : `env -u DB_USER -u DB_PASSWORD -u JWT_SECRET -u ADMIN_EMAIL -u ADMIN_PASSWORD ./mvnw clean test`.

| Service | Étiquette `lot3` (1de7369) | `main` finale (40d5d21) | Échecs |
|---|---|---|---|
| `player-service` | 35 | 43 | 0 |
| `game-service` | 135 | 157 (1 ignoré) | 0 |
| `ladder-service` | 1 | 1 | 0 |
| `market-service` | 24 | 24 | 0 |
| `frontend` | 99 | 130 | 0 |
| **Total** | **294** | **355** | **0** |

Preuves : `TA01` (étiquette `lot3`) et `TA02` (`main` finale).

## 4. Ce que les tests couvrent

- **Parcours joueur** : inscription, connexion, création et lancement d'une partie, abandon en cours de partie (L3-01 à L3-05).
- **Historique, statistiques, classement** : la partie abandonnée apparaît comme défaite, les statistiques donnent 1 partie, 0 victoire, 1 défaite, le classement ne contient aucune IA et se trie par victoires ou par ratio (L3-06 à L3-08b).
- **Sécurité** : classement sans jeton (401), envoi d'un résultat avec un jeton de joueur (403), corps incomplet ou illisible avec un jeton de service (400) (L3-09 à L3-11b).
- **Boutique** : thèmes disponibles, achat (201 avec défi de calcul), thème inconnu (404), bonne réponse (200, le thème devient disponible pour tous), mauvaise réponse (422), défi expiré (410) (L3-12 à L3-14, L3-X1 à L3-X3).
- **Résilience** : market arrêté, la création de partie ne propose que les thèmes de base et ne plante pas (L3-X4).
- **Signalement** par l'API : 201, statut OPEN (L3-X6).

## 5. Anomalies et observations

**Anomalies d'intégration (premier essai du 17/12 sur une branche locale de test).** Avant la fusion finale, une première passe a relevé les points ci-dessous. Chacun a été revu sur la version finale.

| N° | Anomalie | État sur `main` (tag `lot3`) |
|---|---|---|
| T1 | Market : jetons valides refusés (algorithme HS256 imposé, les autres services signent en HS512) | corrigée : l'achat fonctionne avec un jeton de joueur (L3-13) |
| T2 | Market : erreurs métier renvoyées en 403 sans corps (`/error` bloqué) | corrigée : 404, 410 et 422 sont bien renvoyés (L3-14, L3-X2, L3-X3) |
| T3 | Market : `/ping` et Swagger non publics | corrigée : `/ping` répond 200 sur les 4 services ; l'export OpenAPI du market existe |
| T4 | Appel game-service vers market refusé, masqué par le repli sur les thèmes de base | à rejouer avec le market actif : non vérifié dans cette passe |
| T5 | `GameServiceTest` : 8 tests en échec (clients market et ladder non simulés) | corrigée : 135 tests verts |
| T6 | Création de partie en erreur 500 sur une base existante (colonne `result_sent`) | corrigée : création et lancement OK (L3-03, L3-04) |
| T7 | Ladder : test par défaut en échec faute de base de test | corrigée : base H2 pour les tests, 1 test vert |
| T8 | Ladder : POST des résultats avec un corps vide ou illisible renvoyait 500 | corrigée : 400 (L3-11, L3-11b) |
| T9 | Front : pages Historique et Classement absentes | corrigée : pages présentes et fonctionnelles (L3-06, L3-08) |
| T10 | Libellés et icônes de thèmes (cosmétique) | non revérifié |
| T11 | Conflits de fusion entre les branches ladder et market | résolue |
| T12 | Intégration continue rouge pour ladder et market | non revérifiée dans cette passe |

**Observations de la passe finale (aucune n'est bloquante).**

| N° | Observation | Suite |
|---|---|---|
| O1 | Sur `POST /ladder/results`, un corps incomplet avec un jeton de joueur renvoie 400 : la validation du corps passe avant le contrôle du rôle. Avec un corps complet, la réponse est bien 403. | limite notée |
| O2 | L'historique affiche « Défaite » mais pas le motif « abandon ». | limite notée |
| O3 | Le ratio du classement s'affiche avec beaucoup de décimales. | cosmétique |
| O4 | L'OpenAPI du signalement annonce 200, l'API répond 201. | écart de documentation |
| O5 | Premier essai de bonne réponse (L3-X1) : 400, parce que mon script ne lisait pas le format d'opération « ? + 14 = 62 ». Rejoué avec la bonne réponse (48) : 200. | erreur du script de test, pas du service |

## 6. Ce que les tests ne couvrent pas

- **Ladder arrêté (L3-X5)** : non rejoué à la main. Le comportement (échec d'envoi sans blocage de la partie, renvoi ensuite) est couvert par les tests automatiques du `game-service`.
- **Bouton « Signaler » de l'historique** : testé par l'API, pas depuis l'écran (il faut une partie avec un autre joueur humain).
- **Options (`/features`, `shadowAi`, `tournament`, « Mon compte », accueil, tutoriel)** : fusionnées après mes scénarios fonctionnels ; elles sont couvertes par de nouveaux tests automatiques (355 au total) mais n'ont pas été rejouées à la main.
- **`ladder-service`** : un seul test automatique ; sa qualification repose surtout sur les scénarios fonctionnels.
- **Mot de passe administrateur par défaut** : corrigé d'après le descriptif de Rayane, non revérifié dans le code par la testeuse.
- **Version testée à la main** : les 22 scénarios ont été joués sur l'étiquette `lot3` ; ils n'ont pas été rejoués sur la `main` finale (40d5d21).
- **Performance** : non mesurée au Lot 3.
- **Jeton de joueur banni** : limite déjà documentée au Lot 2 (le jeton reste valide jusqu'à son expiration, 1 heure).

## 7. Conclusion

Sur la version finale de `main`, les 355 tests automatiques passent (294 sur l'étiquette `lot3`), et 21 scénarios fonctionnels sur 22 sont validés avec captures sur l'étiquette `lot3` ; le scénario restant est signalé comme non rejoué. Les anomalies d'intégration ont été corrigées avant la remise, et les observations restantes sont mineures.
