package fr.miage.skull.game.tournament;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Une table d'une manche : c'est une vraie partie du game-service. */
@Entity
@Table(name = "tournament_matches")
@Getter @Setter
@NoArgsConstructor
public class TournamentMatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long tournamentId;

    @Column(nullable = false)
    private int roundNumber;

    @Column(nullable = false)
    private int tableIndex;

    @Column(nullable = false)
    private Long gameId;

    /** Comptes des joueurs humains de la table, séparés par des virgules. */
    @Column(nullable = false)
    private String playerIds;

    @Column(nullable = false)
    private boolean finished;

    /** Vainqueur humain de la table ; vide si une IA a gagné. */
    private Long winnerPlayerId;
}
