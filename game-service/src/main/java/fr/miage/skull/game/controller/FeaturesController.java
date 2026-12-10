package fr.miage.skull.game.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Dit au front quelles options facultatives sont activées.
 * Chaque option est éteinte par défaut : le jeu du sujet n'en dépend jamais.
 * Un interrupteur se règle dans application.properties, ou par variable d'environnement
 * (SKULL_OPTIONS_SHADOW_AI_ENABLED, SKULL_OPTIONS_TOURNAMENT_ENABLED).
 */
@RestController
@RequestMapping("/api/v1/features")
@Tag(name = "Options", description = "Options facultatives activées")
@SecurityRequirement(name = "bearerAuth")
public class FeaturesController {

    private final boolean shadowAi;
    private final boolean tournament;

    public FeaturesController(@Value("${skull.options.shadow-ai.enabled:false}") boolean shadowAi,
                              @Value("${skull.options.tournament.enabled:false}") boolean tournament) {
        this.shadowAi = shadowAi;
        this.tournament = tournament;
    }

    @GetMapping
    @Operation(summary = "Lister les options facultatives et leur état")
    public Map<String, Boolean> features() {
        Map<String, Boolean> result = new LinkedHashMap<>();
        result.put("shadowAi", shadowAi);
        result.put("tournament", tournament);
        return result;
    }
}
