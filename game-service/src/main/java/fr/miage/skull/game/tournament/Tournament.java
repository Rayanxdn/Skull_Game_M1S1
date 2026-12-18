package fr.miage.skull.game.tournament;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Un tournoi à élimination : à chaque manche, le vainqueur de chaque table passe à la manche suivante. */
@Entity
@Table(name = "tournaments")
@Getter @Setter
@NoArgsConstructor
public class Tournament {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private Long creatorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TournamentStatus status = TournamentStatus.REGISTRATION;

    /** 0 tant que le tournoi n'est pas lancé. */
    @Column(nullable = false)
    private int currentRound;

    /** Compte du vainqueur ; vide si la finale a été gagnée par une IA. */
    private Long winnerPlayerId;

    private String winnerName;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }
}
