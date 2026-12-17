package fr.miage.skull.ladder.dto.response;

import java.time.Instant;
import java.util.List;

public record PlayerHistoryResponse(
        String gameId,
        Instant finishedAt,
        int rounds,
        boolean won,
        boolean forfeited,
        int points,
        int discsLeft,
        List<LadderParticipantResultResponse> participants
) {}
