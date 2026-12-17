package fr.miage.skull.ladder.dto.response;

import java.time.Instant;
import java.util.List;

public record LadderResultResponse(
        String gameId,
        Instant finishedAt,
        int rounds,
        boolean alreadyRecorded,
        List<LadderParticipantResultResponse> participants
) {}
