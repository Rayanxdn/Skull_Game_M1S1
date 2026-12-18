package fr.miage.skull.frontend.controller;

import fr.miage.skull.frontend.client.ApiException;
import fr.miage.skull.frontend.client.GameApiClient;
import fr.miage.skull.frontend.web.SessionKeys;
import jakarta.servlet.http.HttpSession;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/tournaments/{id}/messages")
@ConditionalOnProperty(
    name = "skull.options.tournament.enabled",
    havingValue = "true",
    matchIfMissing = true)
public class TournamentChatController {

    private final GameApiClient api;

    public TournamentChatController(GameApiClient api) {
        this.api = api;
    }

    private String token(HttpSession session) {
        return (String) session.getAttribute(SessionKeys.TOKEN);
    }

    @GetMapping
    public ResponseEntity<?> list(
            @PathVariable Long id, HttpSession session) {

        try {
            return ResponseEntity.ok(
                api.listTournamentMessages(id, token(session)));
        } catch (ApiException e) {
            return ResponseEntity.status(e.getStatus()).build();
        }
    }

    @PostMapping
    public ResponseEntity<?> send(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            HttpSession session) {

        String content = body.getOrDefault("content", "");

        if (content == null || content.isBlank()
                || content.length() > 500) {
            return ResponseEntity.badRequest().build();
        }

        try {
            return ResponseEntity.ok(
                api.sendTournamentMessage(
                    id, content.strip(), token(session)));
        } catch (ApiException e) {
            return ResponseEntity.status(e.getStatus()).build();
        }
    }
}
