package fr.miage.skull.game.security;

/**
 * Vérifie auprès du player-service qu'un joueur dont le jeton est valide a toujours le droit de jouer
 * (ni banni, ni supprimé). Sans cela, un joueur banni garderait un jeton accepté jusqu'à son expiration.
 */
public interface AccountStatusChecker {

    enum Status {
        /** Le compte existe et n'est pas banni. */
        ACTIVE,
        /** Le compte est banni ou n'existe plus : accès refusé. */
        REJECTED,
        /** Le player-service n'a pas pu répondre : on refuse par prudence. */
        UNAVAILABLE
    }

    Status check(String token, Long playerId);
}
