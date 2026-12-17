package fr.miage.skull.ladder.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "ladder_participant_results")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class LadderParticipantResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_result_id", nullable = false)
    private LadderGameResult gameResult;

    @Column(nullable = false)
    private int seat;

    @Column(name = "player_id")
    private Long playerId;

    @Column(nullable = false)
    private String displayName;

    @Column(nullable = false)
    private boolean ai;

    @Column(nullable = false)
    private boolean forfeited;

    @Column(nullable = false)
    private boolean winner;

    @Column(nullable = false)
    private int points;

    @Column(nullable = false)
    private int discsLeft;
}
