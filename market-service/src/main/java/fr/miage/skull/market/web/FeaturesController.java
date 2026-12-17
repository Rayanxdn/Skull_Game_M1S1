package fr.miage.skull.market.web;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Interrupteurs d'options : éteints par défaut, jamais nécessaires au jeu. */
@RestController
public class FeaturesController {
    private final boolean shadowAi;
    private final boolean tournament;

    public FeaturesController(@Value("${skull.options.shadow-ai.enabled:false}") boolean shadowAi,
                              @Value("${skull.options.tournament.enabled:false}") boolean tournament) {
        this.shadowAi = shadowAi;
        this.tournament = tournament;
    }

    @GetMapping("/api/v1/features")
    public Map<String, Boolean> features() {
        return Map.of("shadowAi", shadowAi, "tournament", tournament);
    }
}
