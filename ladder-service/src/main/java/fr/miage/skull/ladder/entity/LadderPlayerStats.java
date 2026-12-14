package fr.miage.skull.ladder.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "ladder_player_stats")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class LadderPlayerStats {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long playerId;

    @Column(nullable = false)
    private String displayName;

    @Column(nullable = false)
    @Builder.Default
    private int gamesPlayed = 0;

    @Column(nullable = false)
    @Builder.Default
    private int wins = 0;

    @Column(nullable = false)
    @Builder.Default
    private int losses = 0;

    public void recordMatch(String latestDisplayName, boolean won) {
        if (latestDisplayName != null && !latestDisplayName.isBlank()) {
            this.displayName = latestDisplayName;
        }
        this.gamesPlayed += 1;
        if (won) {
            this.wins += 1;
        } else {
            this.losses += 1;
        }
    }

    public double getWinRatio() {
        if (gamesPlayed <= 0) {
            return 0.0;
        }
        return (double) wins / gamesPlayed;
    }
}
