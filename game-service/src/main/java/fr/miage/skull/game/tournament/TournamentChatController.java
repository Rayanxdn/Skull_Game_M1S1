package fr.miage.skull.game.tournament;

import fr.miage.skull.game.security.AuthPlayer;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.ArrayList;
import java.util.Collections;

@RestController
@RequestMapping("/api/v1/tournaments/{id}/messages")
@ConditionalOnProperty(
    name = "skull.options.tournament.enabled",
    havingValue = "true",
    matchIfMissing = true)
@RequiredArgsConstructor
@Transactional
public class TournamentChatController {

    private final TournamentEntryRepository entries;
    private final TournamentMessageRepository messages;

    public record MessageRequest(
        @NotBlank @Size(max = 500) String content
    ) {}

    private void checkMember(Long id, AuthPlayer player) {
        if (player == null ||
            !entries.existsByTournamentIdAndPlayerId(id, player.id())) {
            throw new AccessDeniedException(
                "Discussion reservee aux participants.");
        }
    }

    @GetMapping
    public List<TournamentMessage> list(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPlayer player) {

        checkMember(id, player);

        List<TournamentMessage> result = new ArrayList<>(
            messages.findTop100ByTournamentIdOrderByIdDesc(id));

        Collections.reverse(result);
        return result;
    }

    @PostMapping
    public TournamentMessage send(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPlayer player,
            @Valid @RequestBody MessageRequest request) {

        checkMember(id, player);

        String pseudo = player.pseudo();

        if (pseudo == null || pseudo.isBlank()) {
            pseudo = "Joueur #" + player.id();
        }

        return messages.save(new TournamentMessage(
            id, player.id(), pseudo, request.content().strip()));
    }
}
