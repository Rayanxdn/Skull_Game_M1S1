package fr.miage.skull.game.tournament;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.Instant;

@Entity
@Getter
@NoArgsConstructor
@Table(name = "tournament_messages")
public class TournamentMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long tournamentId;

    @Column(nullable = false)
    private Long playerId;

    @Column(nullable = false)
    private String pseudo;

    @Column(nullable = false, length = 500)
    private String content;

    @Column(nullable = false)
    private Instant createdAt;

    public TournamentMessage(Long tournamentId, Long playerId,
                             String pseudo, String content) {
        this.tournamentId = tournamentId;
        this.playerId = playerId;
        this.pseudo = pseudo;
        this.content = content;
        this.createdAt = Instant.now();
    }
}
