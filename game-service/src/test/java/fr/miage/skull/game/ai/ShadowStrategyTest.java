package fr.miage.skull.game.ai;

import fr.miage.skull.game.engine.DiscType;
import fr.miage.skull.game.engine.GameEngine;
import fr.miage.skull.game.engine.GamePhase;
import fr.miage.skull.game.engine.GameState;
import fr.miage.skull.game.engine.Move;
import fr.miage.skull.game.engine.PlayerState;
import fr.miage.skull.game.engine.Simulator;
import fr.miage.skull.game.engine.SkullGameEngine;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class ShadowStrategyTest {

    private final SkullGameEngine engine = new SkullGameEngine();
    private final StandardAiStrategy standard = new StandardAiStrategy();

    private ShadowStrategy shadow(long budgetMs, int hypotheses) {
        return new ShadowStrategy(engine, id -> Optional.empty(), budgetMs, hypotheses);
    }

    /** Première décision libre d'une partie à trois : tout le monde a posé son premier disque. */
    private GameState firstTurn() {
        List<GameEngine.PlayerSetup> setups = List.of(
                new GameEngine.PlayerSetup("1", "J1", false),
                new GameEngine.PlayerSetup("2", "J2", false),
                new GameEngine.PlayerSetup("3", "J3", false));
        return new Simulator(engine).playUntil(engine.initGame(setups), Map.of(), new Random(5), 100,
                s -> s.phase() == GamePhase.TURN_ACTION);
    }

    @Test
    void memeGraine_memeDecision() {
        GameState state = firstTurn();
        String me = state.currentPlayerId();
        ShadowStrategy strategy = shadow(60_000, 40);

        ShadowStrategy.Decision a = strategy.decide(state, me, new Random(7)).orElseThrow();
        ShadowStrategy.Decision b = strategy.decide(state, me, new Random(7)).orElseThrow();

        assertEquals(a.move(), b.move());
        assertEquals(a.explanation(), b.explanation());
    }

    @Test
    void neTrichePas_lesDisquesCachesDesAutresNeChangentPasLaDecision() {
        GameState state = firstTurn();
        String me = state.currentPlayerId();

        // même état, mais le contenu caché des adversaires est échangé (mêmes tailles)
        List<PlayerState> swapped = new ArrayList<>();
        for (PlayerState p : state.players()) {
            if (p.playerId().equals(me)) {
                swapped.add(p);
                continue;
            }
            boolean putSkull = !p.stack().contains(DiscType.SKULL);
            List<DiscType> stack = new ArrayList<>();
            for (int i = 0; i < p.stack().size(); i++) {
                stack.add(putSkull ? DiscType.SKULL : DiscType.FLOWER);
            }
            List<DiscType> hand = new ArrayList<>();
            for (int i = 0; i < p.hand().size(); i++) {
                hand.add(DiscType.FLOWER);
            }
            swapped.add(new PlayerState(p.playerId(), p.displayName(), p.isAi(), hand, stack, p.revealed(),
                    p.lostDiscsCount(), p.points(), p.passedInRound(), p.eliminated()));
        }
        GameState other = state.withPlayers(swapped);

        ShadowStrategy strategy = shadow(60_000, 40);
        Move real = strategy.decide(state, me, new Random(11)).orElseThrow().move();
        Move changed = strategy.decide(other, me, new Random(11)).orElseThrow().move();

        assertEquals(real, changed);
    }

    @Test
    void budgetEpuise_pasDeDecision() {
        GameState state = firstTurn();
        assertTrue(shadow(0, 40).decide(state, state.currentPlayerId(), new Random(1)).isEmpty());
    }

    @Test
    void moteurEnPanne_replieSurLIAStandard() {
        GameEngine broken = new GameEngine() {
            @Override
            public GameState initGame(List<PlayerSetup> players) {
                throw new IllegalStateException("panne");
            }

            @Override
            public GameState applyMove(GameState state, String playerId, Move move, Random random) {
                throw new IllegalStateException("panne");
            }
        };
        GameState state = firstTurn();
        String me = state.currentPlayerId();
        AiView view = StandardPolicy.viewOf(state, state.player(me).orElseThrow());

        AiAction action = new ShadowStrategy(broken, id -> Optional.empty(), 60_000, 40)
                .decideOrFallback(state, me, view, new Random(3), standard);

        assertNotNull(action);
    }

    @Test
    void pasSonTour_pasDeDecision() {
        GameState state = firstTurn();
        String other = state.players().stream().map(PlayerState::playerId)
                .filter(id -> !id.equals(state.currentPlayerId())).findFirst().orElseThrow();
        assertTrue(shadow(60_000, 40).decide(state, other, new Random(1)).isEmpty());
    }

    @Test
    void partieComplete_avecUnJoueurDeLOmbre_seTermine() {
        StandardPolicy std = new StandardPolicy();
        ShadowStrategy strategy = shadow(60_000, 25);
        Simulator.Policy shadowPolicy = (state, playerId, random) -> {
            if (state.phase() == GamePhase.TURN_ACTION || state.phase() == GamePhase.BIDDING) {
                Optional<ShadowStrategy.Decision> d = strategy.decide(state, playerId, random);
                if (d.isPresent()) {
                    return d.get().move();
                }
            }
            return std.choose(state, playerId, random);
        };
        for (int game = 0; game < 5; game++) {
            List<GameEngine.PlayerSetup> setups = List.of(
                    new GameEngine.PlayerSetup("1", "J1", true),
                    new GameEngine.PlayerSetup("2", "J2", true),
                    new GameEngine.PlayerSetup("3", "J3", true));
            Map<String, Simulator.Policy> policies = new HashMap<>();
            policies.put("1", shadowPolicy);
            policies.put("2", std);
            policies.put("3", std);
            GameState end = new Simulator(engine).playUntilFinished(
                    engine.initGame(setups), policies, new Random(100 + game), 5000);
            assertEquals(GamePhase.FINISHED, end.phase());
            assertNotNull(end.winnerId());
        }
    }
}
