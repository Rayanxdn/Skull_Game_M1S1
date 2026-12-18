package fr.miage.skull.game.tournament;

import fr.miage.skull.game.security.AuthPlayer;
import fr.miage.skull.game.tournament.TournamentDtos.CreateTournamentRequest;
import fr.miage.skull.game.tournament.TournamentDtos.TournamentView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * API de l'option « tournoi ». Absente (404) tant que {@code skull.options.tournament.enabled} vaut false.
 */
@RestController
@RequestMapping("/api/v1/tournaments")
@ConditionalOnProperty(name = "skull.options.tournament.enabled", havingValue = "true", matchIfMissing = true)
@Tag(name = "Tournois", description = "Option : tournoi à élimination")
@SecurityRequirement(name = "bearerAuth")
public class TournamentController {

    private final TournamentService service;

    public TournamentController(TournamentService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Créer un tournoi")
    @ApiResponse(responseCode = "201", description = "Tournoi créé, le créateur est inscrit")
    public ResponseEntity<TournamentView> create(@Valid @RequestBody CreateTournamentRequest request,
                                                 @AuthenticationPrincipal AuthPlayer player) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(request.name(), player.id(), displayName(player)));
    }

    @GetMapping
    @Operation(summary = "Lister les tournois")
    public List<TournamentView> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Afficher un tournoi (fait avancer la manche si toutes ses parties sont finies)")
    @ApiResponse(responseCode = "404", description = "Tournoi introuvable")
    public TournamentView get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping("/{id}/join")
    @Operation(summary = "S'inscrire à un tournoi")
    @ApiResponse(responseCode = "409", description = "Inscriptions closes ou tournoi complet")
    public TournamentView join(@PathVariable Long id, @AuthenticationPrincipal AuthPlayer player) {
        return service.join(id, player.id(), displayName(player));
    }

    @PostMapping("/{id}/leave")
    @Operation(summary = "Se désinscrire (avant le lancement)")
    @ApiResponse(responseCode = "204", description = "Tournoi supprimé faute d'inscrits")
    public ResponseEntity<TournamentView> leave(@PathVariable Long id, @AuthenticationPrincipal AuthPlayer player) {
        TournamentView view = service.leave(id, player.id());
        return view == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(view);
    }

    @PostMapping("/{id}/start")
    @Operation(summary = "Lancer le tournoi (créateur, 2 joueurs au moins)")
    @ApiResponse(responseCode = "403", description = "Réservé au créateur")
    @ApiResponse(responseCode = "409", description = "Déjà lancé ou pas assez de joueurs")
    public TournamentView start(@PathVariable Long id, @AuthenticationPrincipal AuthPlayer player) {
        return service.start(id, player.id());
    }

    private static String displayName(AuthPlayer player) {
        if (player.pseudo() != null && !player.pseudo().isBlank()) {
            return player.pseudo();
        }
        if (player.email() != null && player.email().contains("@")) {
            return player.email().substring(0, player.email().indexOf('@'));
        }
        return "Joueur #" + player.id();
    }
}
