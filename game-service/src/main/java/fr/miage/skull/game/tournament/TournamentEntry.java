package fr.miage.skull.game.tournament;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Un joueur inscrit à un tournoi. */
@Entity
@Table(name = "tournament_entries")
@Getter @Setter
@NoArgsConstructor
public class TournamentEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long tournamentId;

    @Column(nullable = false)
    private Long playerId;

    @Column(nullable = false)
    private String displayName;

    @Column(nullable = false)
    private boolean eliminated;

    public TournamentEntry(Long tournamentId, Long playerId, String displayName) {
        this.tournamentId = tournamentId;
        this.playerId = playerId;
        this.displayName = displayName;
    }
}
