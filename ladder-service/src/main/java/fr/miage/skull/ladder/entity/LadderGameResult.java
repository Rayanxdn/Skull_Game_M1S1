package fr.miage.skull.ladder.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ladder_game_results")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class LadderGameResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String gameId;

    @Column(nullable = false)
    private Instant finishedAt;

    @Column(nullable = false)
    private int rounds;

    @OneToMany(mappedBy = "gameResult", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("seat ASC")
    @Builder.Default
    private List<LadderParticipantResult> participants = new ArrayList<>();

    public void addParticipant(LadderParticipantResult participant) {
        participant.setGameResult(this);
        this.participants.add(participant);
    }
}
