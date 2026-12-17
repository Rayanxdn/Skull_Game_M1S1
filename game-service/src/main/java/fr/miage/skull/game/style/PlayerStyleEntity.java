package fr.miage.skull.game.style;

import fr.miage.skull.game.ai.PlayerStyle;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Compteurs du style de jeu d'un joueur humain, mis à jour à la fin de chaque partie (option « Joueur de l'ombre »). */
@Entity
@Table(name = "player_style")
@Getter
@Setter
@NoArgsConstructor
public class PlayerStyleEntity {

    @Id
    @Column(name = "player_id")
    private Long playerId;

    private long gamesPlayed;
    private long biddingDecisions;
    private long withdraws;
    private long raises;
    private long raiseTotal;
    private long bidsResolved;
    private long bidsLost;

    public PlayerStyleEntity(Long playerId) {
        this.playerId = playerId;
    }

    /** Ajoute ce qui s'est passé pendant une partie. */
    public void addGame(StyleRecorder.Tally t) {
        gamesPlayed++;
        biddingDecisions += t.decisions;
        withdraws += t.withdraws;
        raises += t.raises;
        raiseTotal += t.raiseTotal;
        bidsResolved += t.resolved;
        bidsLost += t.lost;
    }

    public PlayerStyle toStyle() {
        return new PlayerStyle(gamesPlayed,
                bidsResolved == 0 ? 0.0 : (double) bidsLost / bidsResolved,
                biddingDecisions == 0 ? 0.0 : (double) withdraws / biddingDecisions,
                raises == 0 ? 0.0 : (double) raiseTotal / raises);
    }
}
