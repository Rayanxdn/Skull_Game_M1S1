package fr.miage.skull.ladder.controller;

import fr.miage.skull.ladder.dto.request.LadderResultRequest;
import fr.miage.skull.ladder.dto.response.LadderResultResponse;
import fr.miage.skull.ladder.dto.response.PlayerHistoryResponse;
import fr.miage.skull.ladder.dto.response.PlayerStatsResponse;
import fr.miage.skull.ladder.dto.response.RankingEntryResponse;
import fr.miage.skull.ladder.security.AuthPlayer;
import fr.miage.skull.ladder.service.LadderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Contrôleur REST exposant les endpoints du ladder (enregistrement idempotent des résultats
 * de parties, classement des joueurs humains, statistiques et historique).
 * <p>
 * Toutes les routes sont sous {@code /api/v1/ladder} et requièrent un jeton JWT valide.
 * </p>
 */
@RestController
@RequestMapping("/api/v1/ladder")
@Tag(name = "Ladder Service", description = "Classement, statistiques et historique des parties")
@SecurityRequirement(name = "bearerAuth")
public class LadderController {

    private final LadderService ladderService;

    /**
     * Construit le contrôleur avec son service métier dédié.
     *
     * @param ladderService service gérant les résultats, le classement, les stats et l'historique
     */
    public LadderController(LadderService ladderService) {
        this.ladderService = ladderService;
    }

    /**
     * Enregistre de manière idempotente le résultat d'une partie terminée (réservé au rôle {@code SERVICE}).
     *
     * @param request payload contenant {@code gameId}, {@code finishedAt}, {@code rounds} et les participants
     * @return une {@link ResponseEntity} avec le statut HTTP 201 (Created) et le résultat enregistré
     */
    @PostMapping("/results")
    @PreAuthorize("hasRole('SERVICE')")
    @Operation(summary = "Enregistrer le résultat d'une partie (SERVICE uniquement)")
    @ApiResponse(responseCode = "201", description = "Résultat enregistré ou déjà traité de façon idempotente")
    @ApiResponse(responseCode = "400", description = "Requête invalide")
    @ApiResponse(responseCode = "401", description = "Jeton JWT manquant ou invalide")
    @ApiResponse(responseCode = "403", description = "Accès réservé au rôle SERVICE")
    public ResponseEntity<LadderResultResponse> recordResult(@Valid @RequestBody LadderResultRequest request) {
        LadderResultResponse response = ladderService.recordResult(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Retourne le classement des joueurs humains (les IA sont exclues).
     *
     * @param sort  critère de tri ({@code wins} par défaut ou {@code ratio})
     * @param limit nombre maximal d'entrées retournées (optionnel)
     * @return une {@link ResponseEntity} avec le statut HTTP 200 (OK) et la liste classée
     */
    @GetMapping("/ranking")
    @Operation(summary = "Consulter le classement des joueurs humains")
    @ApiResponse(responseCode = "200", description = "Classement récupéré avec succès")
    @ApiResponse(responseCode = "400", description = "Paramètres de tri ou de limite invalides")
    @ApiResponse(responseCode = "401", description = "Jeton JWT manquant ou invalide")
    public ResponseEntity<List<RankingEntryResponse>> getRanking(
            @RequestParam(required = false, defaultValue = "wins") String sort,
            @RequestParam(required = false) Integer limit
    ) {
        List<RankingEntryResponse> ranking = ladderService.getRanking(sort, limit);
        return ResponseEntity.ok(ranking);
    }

    /**
     * Retourne les statistiques cumulées d'un joueur (accessible au joueur lui-même ou à un {@code ADMIN}).
     *
     * @param id     identifiant du joueur ciblé
     * @param player identité authentifiée extraite du jeton JWT
     * @return une {@link ResponseEntity} avec le statut HTTP 200 (OK) et les statistiques du joueur
     */
    @GetMapping("/players/{id}/stats")
    @Operation(summary = "Consulter les statistiques d'un joueur")
    @ApiResponse(responseCode = "200", description = "Statistiques récupérées avec succès")
    @ApiResponse(responseCode = "401", description = "Jeton JWT manquant ou invalide")
    @ApiResponse(responseCode = "403", description = "Accès interdit aux statistiques d'un autre joueur sans rôle ADMIN")
    public ResponseEntity<PlayerStatsResponse> getPlayerStats(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPlayer player
    ) {
        Long requesterId = player != null ? player.id() : null;
        boolean isAdmin = hasRole(player, "ADMIN");
        PlayerStatsResponse stats = ladderService.getPlayerStats(id, requesterId, isAdmin);
        return ResponseEntity.ok(stats);
    }

    /**
     * Retourne l'historique des parties terminées d'un joueur (accessible au joueur lui-même ou à un {@code ADMIN}).
     *
     * @param id     identifiant du joueur ciblé
     * @param player identité authentifiée extraite du jeton JWT
     * @return une {@link ResponseEntity} avec le statut HTTP 200 (OK) et l'historique des parties
     */
    @GetMapping("/players/{id}/history")
    @Operation(summary = "Consulter l'historique des parties d'un joueur")
    @ApiResponse(responseCode = "200", description = "Historique récupéré avec succès")
    @ApiResponse(responseCode = "401", description = "Jeton JWT manquant ou invalide")
    @ApiResponse(responseCode = "403", description = "Accès interdit à l'historique d'un autre joueur sans rôle ADMIN")
    public ResponseEntity<List<PlayerHistoryResponse>> getPlayerHistory(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPlayer player
    ) {
        Long requesterId = player != null ? player.id() : null;
        boolean isAdmin = hasRole(player, "ADMIN");
        List<PlayerHistoryResponse> history = ladderService.getPlayerHistory(id, requesterId, isAdmin);
        return ResponseEntity.ok(history);
    }

    /**
     * Vérifie si le joueur authentifié possède le rôle demandé dans son jeton JWT.
     *
     * @param player identité authentifiée extraite du jeton JWT
     * @param role   nom du rôle à vérifier (ex. {@code ADMIN})
     * @return {@code true} si le rôle est présent, {@code false} sinon
     */
    private boolean hasRole(AuthPlayer player, String role) {
        return player != null && player.roles() != null && player.roles().contains(role);
    }
}
