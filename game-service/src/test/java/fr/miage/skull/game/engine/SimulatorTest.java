package fr.miage.skull.game.engine;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class SimulatorTest {

    private final SkullGameEngine engine = new SkullGameEngine();
    private final Simulator simulator = new Simulator(engine);

    private GameState start() {
        return engine.initGame(List.of(
                new GameEngine.PlayerSetup("a", "A", true),
                new GameEngine.PlayerSetup("b", "B", true),
                new GameEngine.PlayerSetup("c", "C", true)));
    }

    @Test
    void partieComplete_seTermineAvecUnVainqueur() {
        GameState end = simulator.playUntilFinished(start(), Map.of(), new Random(7), 10_000);

        assertEquals(GamePhase.FINISHED, end.phase());
        assertNotNull(end.winnerId());
    }

    @Test
    void memeGraine_memeResultat() {
        GameState first = simulator.playUntilFinished(start(), Map.of(), new Random(123), 10_000);
        GameState second = simulator.playUntilFinished(start(), Map.of(), new Random(123), 10_000);

        assertEquals(first, second);
    }

    @Test
    void etatDeDepart_resteIntact() {
        GameState start = start();

        simulator.playUntilFinished(start, Map.of(), new Random(7), 10_000);

        assertEquals(GamePhase.INITIAL_PLACEMENT, start.phase());
        assertEquals(1, start.roundNumber());
        assertTrue(start.players().stream().allMatch(p -> p.stack().isEmpty()));
    }

    @Test
    void arretALaFinDeLaManche() {
        GameState start = start();

        GameState end = simulator.playUntil(start, Map.of(), new Random(7), 10_000,
                s -> s.roundNumber() > start.roundNumber());

        assertEquals(2, end.roundNumber());
    }

    @Test
    void trop_de_coups_leveUneException() {
        assertThrows(IllegalStateException.class,
                () -> simulator.playUntilFinished(start(), Map.of(), new Random(7), 3));
    }

    @Test
    void uneFacon_de_jouer_par_joueur_estUtilisee() {
        AtomicInteger appels = new AtomicInteger();
        Simulator.Policy compteur = (state, id, random) -> {
            appels.incrementAndGet();
            return Simulator.RANDOM_LEGAL.choose(state, id, random);
        };

        simulator.playUntilFinished(start(), Map.of("a", compteur), new Random(7), 10_000);

        assertTrue(appels.get() > 0);
    }
}
