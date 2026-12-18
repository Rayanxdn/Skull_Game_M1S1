package fr.miage.skull.game.tournament;

/** Étapes de la vie d'un tournoi. */
public enum TournamentStatus {
    /** Inscriptions ouvertes. */
    REGISTRATION,
    /** Les parties d'une manche sont en cours. */
    IN_PROGRESS,
    /** La finale est jouée. */
    FINISHED
}
