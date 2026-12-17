package fr.miage.skull.ladder.dto.response;

public record PlayerStatsResponse(
        Long playerId,
        String displayName,
        int gamesPlayed,
        int wins,
        int losses,
        double winRatio
) {}
