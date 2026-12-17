package fr.miage.skull.game.ai;

import fr.miage.skull.game.engine.GameEngine;
import fr.miage.skull.game.engine.GamePhase;
import fr.miage.skull.game.engine.GameState;
import fr.miage.skull.game.engine.Simulator;
import fr.miage.skull.game.engine.SkullGameEngine;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/**
 * Mesure pour la soutenance : un « Joueur de l'ombre » contre deux IA standard, sur N parties.
 * Ne tourne que sur demande :
 * {@code ./mvnw test -Dtest=ShadowMeasureTest -Dshadow.games=1000}
 */
class ShadowMeasureTest {

    @Test
    @EnabledIfSystemProperty(named = "shadow.games", matches = "\\d+")
    void ombreContreIaStandard() {
        int games = Integer.parseInt(System.getProperty("shadow.games"));
        SkullGameEngine engine = new SkullGameEngine();
        StandardPolicy standard = new StandardPolicy();
        ShadowStrategy strategy = new ShadowStrategy(engine, id -> Optional.empty(), 60_000, 40);
        Simulator.Policy shadowPolicy = (state, playerId, random) -> {
            if (state.phase() == GamePhase.TURN_ACTION || state.phase() == GamePhase.BIDDING) {
                Optional<ShadowStrategy.Decision> d = strategy.decide(state, playerId, random);
                if (d.isPresent()) {
                    return d.get().move();
                }
            }
            return standard.choose(state, playerId, random);
        };

        int shadowWins = 0;
        int finished = 0;
        for (int g = 0; g < games; g++) {
            int seat = g % 3 + 1;   // le Joueur de l'ombre change de place à chaque partie
            List<GameEngine.PlayerSetup> setups = new ArrayList<>();
            for (int i = 1; i <= 3; i++) {
                setups.add(new GameEngine.PlayerSetup(String.valueOf(i), "J" + i, true));
            }
            Map<String, Simulator.Policy> policies = new HashMap<>();
            for (int i = 1; i <= 3; i++) {
                policies.put(String.valueOf(i), i == seat ? shadowPolicy : standard);
            }
            GameState end = new Simulator(engine)
                    .playUntilFinished(engine.initGame(setups), policies, new Random(1000 + g), 5000);
            if (end.phase() == GamePhase.FINISHED) {
                finished++;
            }
            if (String.valueOf(seat).equals(end.winnerId())) {
                shadowWins++;
            }
        }
        System.out.printf("MESURE : %d parties, %d terminées, Joueur de l'ombre : %d victoires (%.1f %%) contre 33,3 %% au hasard.%n",
                games, finished, shadowWins, 100.0 * shadowWins / games);
    }
}
