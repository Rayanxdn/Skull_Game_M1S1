package fr.miage.skull.ladder.dto.response;

public record LadderParticipantResultResponse(
        int seat,
        Long playerId,
        String displayName,
        boolean ai,
        boolean forfeited,
        boolean winner,
        int points,
        int discsLeft
) {}
