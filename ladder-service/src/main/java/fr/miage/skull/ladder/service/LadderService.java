package fr.miage.skull.ladder.service;

import fr.miage.skull.ladder.dto.request.LadderParticipantRequest;
import fr.miage.skull.ladder.dto.request.LadderResultRequest;
import fr.miage.skull.ladder.dto.response.LadderResultResponse;
import fr.miage.skull.ladder.dto.response.PlayerHistoryResponse;
import fr.miage.skull.ladder.dto.response.PlayerStatsResponse;
import fr.miage.skull.ladder.dto.response.RankingEntryResponse;
import fr.miage.skull.ladder.entity.LadderGameResult;
import fr.miage.skull.ladder.entity.LadderParticipantResult;
import fr.miage.skull.ladder.entity.LadderPlayerStats;
import fr.miage.skull.ladder.mapper.LadderMapper;
import fr.miage.skull.ladder.repository.LadderGameResultRepository;
import fr.miage.skull.ladder.repository.LadderParticipantResultRepository;
import fr.miage.skull.ladder.repository.LadderPlayerStatsRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Service métier gérant l'enregistrement idempotent des résultats de parties,
 * le calcul des statistiques humaines, le classement et la consultation de l'historique.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class LadderService {

    private static final int DEFAULT_RANKING_LIMIT = 20;
    private static final int MAX_RANKING_LIMIT = 100;

    private final LadderGameResultRepository gameResultRepository;
    private final LadderParticipantResultRepository participantResultRepository;
    private final LadderPlayerStatsRepository playerStatsRepository;
    private final LadderMapper ladderMapper;

    /**
     * Enregistre le résultat d'une partie terminée de manière idempotente selon {@code gameId}.
     * <p>
     * Si {@code gameId} a déjà été enregistré, aucun doublon n'est créé et le résultat existant
     * est retourné. Sinon, la partie et ses participants sont persistés, et les statistiques
     * cumulées sont mises à jour uniquement pour les joueurs humains (les IA ne sont jamais
     * classées, et un joueur ayant abandonné compte comme perdu).
     * </p>
     *
     * @param request le résultat complet de la partie envoyé par {@code game-service}
     * @return la représentation du résultat enregistré (avec {@code alreadyRecorded = true} en cas de rejeu)
     */
    public LadderResultResponse recordResult(LadderResultRequest request) {
        Optional<LadderGameResult> existing = gameResultRepository.findByGameId(request.gameId());
        if (existing.isPresent()) {
            return ladderMapper.toResultResponse(existing.get(), true);
        }

        LadderGameResult gameResult = LadderGameResult.builder()
                .gameId(request.gameId())
                .finishedAt(request.finishedAt())
                .rounds(request.rounds())
                .build();

        for (LadderParticipantRequest participantReq : request.participants()) {
            LadderParticipantResult participantEntity = ladderMapper.toParticipantEntity(participantReq);
            gameResult.addParticipant(participantEntity);
        }

        LadderGameResult saved = gameResultRepository.save(gameResult);
        updateHumanStats(saved.getParticipants());

        return ladderMapper.toResultResponse(saved, false);
    }

    /**
     * Retourne le classement des joueurs humains trié selon le critère demandé
     * ({@code wins} par défaut ou {@code ratio}) et limité au nombre d'entrées spécifié.
     *
     * @param sort  critère de tri ({@code "wins"} ou {@code "ratio"}, {@code "wins"} par défaut)
     * @param limit nombre maximum de lignes à retourner (par défaut {@code 20}, borné entre {@code 1} et {@code 100})
     * @return la liste ordonnée des entrées du classement (les IA n'y figurent jamais)
     */
    @Transactional(readOnly = true)
    public List<RankingEntryResponse> getRanking(String sort, Integer limit) {
        int resolvedLimit = normalizeLimit(limit);
        String normalizedSort = sort == null ? "wins" : sort.trim().toLowerCase(Locale.ROOT);

        List<LadderPlayerStats> candidates;
        if ("ratio".equals(normalizedSort)) {
            candidates = playerStatsRepository.findByGamesPlayedGreaterThan(0).stream()
                    .sorted(Comparator
                            .comparingDouble(LadderPlayerStats::getWinRatio).reversed()
                            .thenComparing(Comparator.comparingInt(LadderPlayerStats::getWins).reversed())
                            .thenComparingLong(LadderPlayerStats::getPlayerId))
                    .limit(resolvedLimit)
                    .toList();
        } else if ("wins".equals(normalizedSort)) {
            candidates = playerStatsRepository.findByGamesPlayedGreaterThanOrderByWinsDescGamesPlayedAsc(
                    0,
                    Limit.of(resolvedLimit)
            );
        } else {
            throw new IllegalArgumentException("Critère de tri invalide : " + sort + ". Valeurs autorisées : wins, ratio.");
        }

        AtomicInteger rankCounter = new AtomicInteger(1);
        return candidates.stream()
                .map(stats -> ladderMapper.toRankingEntryResponse(rankCounter.getAndIncrement(), stats))
                .toList();
    }

    /**
     * Retourne les statistiques cumulées d'un joueur donné, après vérification des droits d'accès.
     * <p>
     * Un joueur connecté ne peut consulter que ses propres statistiques ; un administrateur
     * ({@code ADMIN}) peut consulter celles de n'importe quel joueur.
     * </p>
     *
     * @param targetPlayerId   identifiant du joueur dont on demande les statistiques
     * @param requesterId      identifiant de l'utilisateur authentifié (peut être {@code null} si admin technique)
     * @param requesterIsAdmin {@code true} si l'utilisateur authentifié possède le rôle {@code ADMIN}
     * @return les statistiques du joueur (initialisées à zéro si aucune partie n'a encore été enregistrée)
     * @throws AccessDeniedException si l'utilisateur n'est ni le joueur concerné ni administrateur
     */
    @Transactional(readOnly = true)
    public PlayerStatsResponse getPlayerStats(Long targetPlayerId, Long requesterId, boolean requesterIsAdmin) {
        verifyPlayerAccess(targetPlayerId, requesterId, requesterIsAdmin);

        LadderPlayerStats stats = playerStatsRepository.findByPlayerId(targetPlayerId).orElse(null);
        String displayName = stats != null ? stats.getDisplayName() : "Joueur #" + targetPlayerId;
        return ladderMapper.toStatsResponse(targetPlayerId, displayName, stats);
    }

    /**
     * Retourne l'historique des parties terminées d'un joueur donné, après vérification des droits d'accès.
     * <p>
     * Un joueur connecté ne peut consulter que son propre historique ; un administrateur
     * ({@code ADMIN}) peut consulter celui de n'importe quel joueur.
     * </p>
     *
     * @param targetPlayerId   identifiant du joueur dont on demande l'historique
     * @param requesterId      identifiant de l'utilisateur authentifié (peut être {@code null} si admin technique)
     * @param requesterIsAdmin {@code true} si l'utilisateur authentifié possède le rôle {@code ADMIN}
     * @return la liste des parties jouées par le joueur, triées de la plus récente à la plus ancienne
     * @throws AccessDeniedException si l'utilisateur n'est ni le joueur concerné ni administrateur
     */
    @Transactional(readOnly = true)
    public List<PlayerHistoryResponse> getPlayerHistory(Long targetPlayerId, Long requesterId, boolean requesterIsAdmin) {
        verifyPlayerAccess(targetPlayerId, requesterId, requesterIsAdmin);

        return participantResultRepository.findByPlayerIdAndAiFalseOrderByGameResult_FinishedAtDesc(targetPlayerId)
                .stream()
                .map(ladderMapper::toHistoryResponse)
                .toList();
    }

    /**
     * Recherche un résultat de partie par son identifiant métier {@code gameId} ou lève une exception
     * s'il est introuvable.
     *
     * @param gameId identifiant de la partie recherchée
     * @return l'entité {@link LadderGameResult} correspondante
     * @throws EntityNotFoundException si aucune partie n'existe pour cet identifiant
     */
    @Transactional(readOnly = true)
    public LadderGameResult findGameResultOrThrow(String gameId) {
        return gameResultRepository.findByGameId(gameId)
                .orElseThrow(() -> new EntityNotFoundException("Résultat de partie introuvable : " + gameId));
    }

    /**
     * Met à jour les statistiques cumulées ({@link LadderPlayerStats}) uniquement pour les participants
     * humains identifiés ({@code !ai && playerId != null}).
     * <p>
     * Un joueur n'est comptabilisé comme victorieux que s'il est humain, non abandonné
     * ({@code !forfeited}) et marqué {@code winner}. Tout joueur ayant abandonné compte comme perdu.
     * </p>
     *
     * @param participants liste des participants enregistrés pour la partie terminée
     */
    private void updateHumanStats(List<LadderParticipantResult> participants) {
        for (LadderParticipantResult participant : participants) {
            if (participant.isAi() || participant.getPlayerId() == null) {
                continue;
            }

            boolean won = !participant.isForfeited() && participant.isWinner();
            LadderPlayerStats stats = playerStatsRepository.findByPlayerId(participant.getPlayerId())
                    .orElseGet(() -> LadderPlayerStats.builder()
                            .playerId(participant.getPlayerId())
                            .displayName(participant.getDisplayName())
                            .build());

            stats.recordMatch(participant.getDisplayName(), won);
            playerStatsRepository.save(stats);
        }
    }

    /**
     * Vérifie que le demandeur a le droit d'accéder aux données de {@code targetPlayerId}
     * (soit il s'agit de son propre identifiant, soit il dispose du rôle {@code ADMIN}).
     *
     * @param targetPlayerId   identifiant du joueur ciblé
     * @param requesterId      identifiant du joueur authentifié
     * @param requesterIsAdmin {@code true} si l'appelant est administrateur
     * @throws AccessDeniedException si l'accès n'est pas autorisé
     */
    private void verifyPlayerAccess(Long targetPlayerId, Long requesterId, boolean requesterIsAdmin) {
        if (requesterIsAdmin) {
            return;
        }
        if (requesterId == null || !requesterId.equals(targetPlayerId)) {
            throw new AccessDeniedException("Vous ne pouvez consulter que vos propres données.");
        }
    }

    /**
     * Normalise et borne la taille du classement demandé afin d'éviter des requêtes excessives.
     *
     * @param limit limite demandée dans la requête (peut être {@code null})
     * @return une limite comprise entre {@code 1} et {@code MAX_RANKING_LIMIT} ({@code DEFAULT_RANKING_LIMIT} par défaut)
     */
    private int normalizeLimit(Integer limit) {
        if (limit == null) {
            return DEFAULT_RANKING_LIMIT;
        }
        if (limit < 1) {
            throw new IllegalArgumentException("La limite du classement doit être supérieure ou égale à 1.");
        }
        return Math.min(limit, MAX_RANKING_LIMIT);
    }
}
