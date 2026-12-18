package fr.miage.skull.game.tournament;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Objets échangés par l'API des tournois. */
public final class TournamentDtos {

    private TournamentDtos() {
    }

    public record CreateTournamentRequest(
            @NotBlank(message = "Le tournoi doit avoir un nom")
            @Size(max = 60, message = "Nom trop long")
            String name) {
    }

    public record EntryView(Long playerId, String displayName, boolean eliminated) {
    }

    public record MatchView(int round, int table, Long gameId, List<Long> playerIds,
                            List<String> playerNames, boolean finished, String winnerName) {
    }

    public record TournamentView(Long id, String name, TournamentStatus status, int currentRound,
                                 Long creatorId, String winnerName,
                                 List<EntryView> entries, List<MatchView> matches) {
    }
}
