package fr.miage.skull.game.client;

import java.time.Instant;
import java.util.List;

public record LadderResultPayload(
        Long gameId,
        Instant finishedAt,
        int rounds,
        List<ParticipantPayload> participants
) {
    public record ParticipantPayload(
            int seat,
            Long playerId,
            String displayName,
            boolean ai,
            boolean forfeited,
            boolean winner,
            int points,
            int discsLeft
    ) {}
}

