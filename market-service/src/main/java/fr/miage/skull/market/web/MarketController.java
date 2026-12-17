
package fr.miage.skull.market.web;

import fr.miage.skull.market.domain.Challenge;
import fr.miage.skull.market.domain.Theme;
import fr.miage.skull.market.service.MarketService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/market")
public class MarketController {

    public record ThemeDto(
            String code,
            String name,
            int price,
            boolean base) {

        static ThemeDto of(Theme t) {
            return new ThemeDto(
                    t.getCode(),
                    t.getName(),
                    t.getPrice(),
                    t.isBase()
            );
        }
    }

    public record PurchaseResponse(
            UUID challengeId,
            String operation,
            Instant expiresAt) {}

    public record AnswerRequest(
            @NotNull Integer answer) {}

    private final MarketService service;

    public MarketController(MarketService service) {
        this.service = service;
    }

    @GetMapping("/themes")
    public List<ThemeDto> catalogue() {
        return service.catalogue()
                .stream()
                .map(ThemeDto::of)
                .toList();
    }

    @GetMapping("/themes/available")
    public Set<String> available() {
        return service.availableCodes();
    }

    @PostMapping("/themes/{code}/purchase")
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseResponse purchase(
            @PathVariable String code,
            Authentication auth) {

        Challenge ch = service.startPurchase(
                code.toUpperCase(Locale.ROOT),
                playerId(auth)
        );

        return new PurchaseResponse(
                ch.getId(),
                ch.getOperation(),
                ch.getExpiresAt()
        );
    }

    @PostMapping("/purchases/{challengeId}/answer")
    @ResponseStatus(HttpStatus.OK)
    public void answer(
            @PathVariable UUID challengeId,
            @Valid @RequestBody AnswerRequest body,
            Authentication auth) {

        service.answer(
                challengeId,
                playerId(auth),
                body.answer()
        );
    }

    private Long playerId(Authentication auth) {

        if (auth instanceof JwtAuthenticationToken jwtAuth) {

            Object id = jwtAuth.getToken().getClaims().get("id");

            if (id != null) {
                try {
                    return Long.valueOf(id.toString());
                } catch (NumberFormatException e) {
                    throw new ResponseStatusException(
                            HttpStatus.FORBIDDEN,
                            "Identifiant joueur invalide"
                    );
                }
            }
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Jeton sans identifiant joueur valide"
        );
    }
}
