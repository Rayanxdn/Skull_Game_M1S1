package fr.miage.skull.ladder.dto.response;

public record RankingEntryResponse(
        int rank,
        Long playerId,
        String displayName,
        int gamesPlayed,
        int wins,
        int losses,
        double winRatio
) {}
