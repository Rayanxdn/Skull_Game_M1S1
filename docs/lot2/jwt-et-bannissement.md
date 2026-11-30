# JWT du game-service et joueur banni (Lot 2)

## Fonctionnement

1. Le joueur se connecte au `player-service` (`POST /api/v1/auth/login`), qui renvoie un jeton JWT signé avec `JWT_SECRET`.
2. Le jeton contient l'email (`sub`), l'identifiant (`id`), les rôles (`roles`), la date de création (`iat`) et d'expiration (`exp`).
3. Le client envoie `Authorization: Bearer <jeton>` au `game-service`.
4. Le filtre `JwtAuthFilter` vérifie la signature (même `JWT_SECRET` que le `player-service`) et l'expiration, puis place un `AuthPlayer` (id, email, rôles) dans le contexte de sécurité.
5. Les contrôleurs lisent l'identité du joueur avec `@AuthenticationPrincipal AuthPlayer`, jamais depuis un paramètre envoyé par le client.

Réponses : 401 sans jeton valide (absent, falsifié, expiré), 403 pour un joueur connecté qui n'a pas le droit. Seuls `/ping` et Swagger sont publics.

## Joueur banni : refusé même avec un jeton valide

Un jeton JWT reste valide jusqu'à son expiration (1 heure par défaut, `JWT_EXPIRATION_MS`) : la signature ne dit pas si le joueur a été banni depuis.

Pour cela, après avoir vérifié le jeton, `JwtAuthFilter` appelle `AccountStatusChecker` (implémentation `PlayerServiceAccountChecker`) :

1. il envoie `GET /api/v1/players/{id}` au `player-service` avec le jeton du joueur ;
2. le `player-service` recharge le joueur en base à chaque requête et répond 403 s'il est banni, 401 ou 404 s'il n'existe plus ;
3. le filtre traduit : 200 = accepté, 401, 403 ou 404 = refusé (403), toute autre réponse ou panne = refusé (503, « réessayez »).

Choix assumés :
- **refus par prudence** si le `player-service` est injoignable (délai de 2 secondes) : on préfère bloquer un instant que laisser jouer un joueur banni ;
- **coût** : un appel de plus par requête (le front interroge la partie toutes les 2 à 3 secondes) ; acceptable à cette échelle, un cache de quelques secondes serait la suite logique ;
- **adresse** : variable `PLAYER_API_URL` du `game-service` (`http://player-service:8080` dans Docker Compose) ;
- **tests Spring** : `skull.account-check.enabled=false` dans `src/test/resources`, le vérificateur étant testé séparément par un faux `player-service` HTTP (`PlayerServiceAccountCheckerTest`) et le filtre par `JwtAuthFilterAccountTest`.
