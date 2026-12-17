package fr.miage.skull.ladder.mapper;

import fr.miage.skull.ladder.dto.request.LadderParticipantRequest;
import fr.miage.skull.ladder.dto.response.*;
import fr.miage.skull.ladder.entity.LadderGameResult;
import fr.miage.skull.ladder.entity.LadderParticipantResult;
import fr.miage.skull.ladder.entity.LadderPlayerStats;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Composant chargé de la conversion des données du ladder entre les entités JPA
 * et les DTOs exposés par l'API REST.
 */
@Component
public class LadderMapper {

    /**
     * Convertit un participant du contrat de fin de partie en entité {@link LadderParticipantResult}.
     * <p>
     * Applique la règle métier selon laquelle {@code winner} n'est conservé à {@code true} que pour
     * un joueur humain ({@code ai == false}) n'ayant pas abandonné ({@code forfeited == false}),
     * réinitialise {@code playerId} à {@code null} pour une IA et attribue un nom par défaut si
     * {@code displayName} est absent.
     * </p>
     *
     * @param dto le DTO de participant reçu dans la requête de résultat de partie (peut être {@code null})
     * @return l'entité {@link LadderParticipantResult} correspondante, ou {@code null} si {@code dto} est {@code null}
     */
    public LadderParticipantResult toParticipantEntity(LadderParticipantRequest dto) {
        if (dto == null) return null;
        boolean validWinner = !dto.ai() && !dto.forfeited() && dto.winner();
        Long normalizedPlayerId = dto.ai() ? null : dto.playerId();
        String normalizedName = (dto.displayName() != null && !dto.displayName().isBlank())
                ? dto.displayName()
                : (dto.ai() ? "IA-" + dto.seat() : "Joueur-" + dto.seat());

        return LadderParticipantResult.builder()
                .seat(dto.seat())
                .playerId(normalizedPlayerId)
                .displayName(normalizedName)
                .ai(dto.ai())
                .forfeited(dto.forfeited())
                .winner(validWinner)
                .points(dto.points())
                .discsLeft(dto.discsLeft())
                .build();
    }

    /**
     * Convertit une entité {@link LadderParticipantResult} en DTO de réponse
     * {@link LadderParticipantResultResponse}.
     *
     * @param entity l'entité de résultat d'un participant (peut être {@code null})
     * @return le DTO {@link LadderParticipantResultResponse} correspondant, ou {@code null} si {@code entity} est {@code null}
     */
    public LadderParticipantResultResponse toParticipantResponse(LadderParticipantResult entity) {
        if (entity == null) return null;
        return new LadderParticipantResultResponse(
                entity.getSeat(),
                entity.getPlayerId(),
                entity.getDisplayName(),
                entity.isAi(),
                entity.isForfeited(),
                entity.isWinner(),
                entity.getPoints(),
                entity.getDiscsLeft()
        );
    }

    /**
     * Construit la réponse {@link LadderResultResponse} à partir d'un résultat de partie persisté
     * et de l'indicateur indiquant si la partie avait déjà été enregistrée.
     *
     * @param result          l'entité {@link LadderGameResult} persistée (peut être {@code null})
     * @param alreadyRecorded {@code true} si la partie existait déjà en base (rejeu idempotent), {@code false} sinon
     * @return le DTO {@link LadderResultResponse} complet, ou {@code null} si {@code result} est {@code null}
     */
    public LadderResultResponse toResultResponse(LadderGameResult result, boolean alreadyRecorded) {
        if (result == null) return null;
        List<LadderParticipantResultResponse> participantDtos = result.getParticipants().stream()
                .map(this::toParticipantResponse)
                .toList();

        return new LadderResultResponse(
                result.getGameId(),
                result.getFinishedAt(),
                result.getRounds(),
                alreadyRecorded,
                participantDtos
        );
    }

    /**
     * Convertit les statistiques cumulées d'un joueur en DTO {@link PlayerStatsResponse}.
     * <p>
     * Si aucune statistique n'existe encore en base pour ce joueur, retourne un DTO initialisé à zéro
     * avec l'identifiant et le nom fournis.
     * </p>
     *
     * @param playerId    l'identifiant du joueur
     * @param displayName le nom affiché du joueur
     * @param stats       l'entité {@link LadderPlayerStats} associée au joueur (peut être {@code null})
     * @return le DTO {@link PlayerStatsResponse} correspondant
     */
    public PlayerStatsResponse toStatsResponse(Long playerId, String displayName, LadderPlayerStats stats) {
        if (stats == null) {
            return new PlayerStatsResponse(playerId, displayName, 0, 0, 0, 0.0);
        }
        return new PlayerStatsResponse(
                stats.getPlayerId(),
                stats.getDisplayName(),
                stats.getGamesPlayed(),
                stats.getWins(),
                stats.getLosses(),
                stats.getWinRatio()
        );
    }

    /**
     * Transforme une participation d'un joueur à une partie terminée en entrée d'historique
     * {@link PlayerHistoryResponse}, incluant le détail de la partie et de ses participants.
     *
     * @param participation l'entité {@link LadderParticipantResult} rattachée à la partie terminée
     * @return le DTO {@link PlayerHistoryResponse} représentant cette partie dans l'historique du joueur
     */
    public PlayerHistoryResponse toHistoryResponse(LadderParticipantResult participation) {
        LadderGameResult game = participation.getGameResult();
        List<LadderParticipantResultResponse> allParticipants = game != null
                ? game.getParticipants().stream().map(this::toParticipantResponse).toList()
                : List.of();

        return new PlayerHistoryResponse(
                game != null ? game.getGameId() : null,
                game != null ? game.getFinishedAt() : null,
                game != null ? game.getRounds() : 0,
                participation.isWinner() && !participation.isForfeited() && !participation.isAi(),
                participation.isForfeited(),
                participation.getPoints(),
                participation.getDiscsLeft(),
                allParticipants
        );
    }

    /**
     * Construit une ligne de classement {@link RankingEntryResponse} à partir de son rang et
     * des statistiques cumulées d'un joueur.
     *
     * @param rank  la position du joueur dans le classement (à partir de {@code 1})
     * @param stats les statistiques cumulées du joueur humain
     * @return le DTO {@link RankingEntryResponse} correspondant
     */
    public RankingEntryResponse toRankingEntryResponse(int rank, LadderPlayerStats stats) {
        return new RankingEntryResponse(
                rank,
                stats.getPlayerId(),
                stats.getDisplayName(),
                stats.getGamesPlayed(),
                stats.getWins(),
                stats.getLosses(),
                stats.getWinRatio()
        );
    }
}
