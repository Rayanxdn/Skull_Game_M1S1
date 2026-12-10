package fr.miage.skull.game.engine;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;

/**
 * Fait jouer une partie (ou une manche) sans base de données ni réseau.
 * Les états étant immuables, l'état de départ n'est jamais modifié : on peut le rejouer
 * autant de fois qu'on veut. Avec la même graine, le résultat est identique.
 */
public final class Simulator {

    /** Façon de jouer d'un joueur : choisit un coup parmi ceux permis. */
    @FunctionalInterface
    public interface Policy {
        Move choose(GameState state, String playerId, Random random);
    }

    /** Joue un coup au hasard parmi les coups permis. */
    public static final Policy RANDOM_LEGAL = (state, playerId, random) -> {
        List<Move> moves = LegalMoves.of(state, playerId);
        if (moves.isEmpty()) {
            throw new IllegalStateException("Aucun coup permis pour " + playerId);
        }
        return moves.get(random.nextInt(moves.size()));
    };

    private final GameEngine engine;

    public Simulator(GameEngine engine) {
        this.engine = engine;
    }

    /**
     * Joue jusqu'à la fin de la partie ou jusqu'à ce que {@code stop} soit vrai.
     *
     * @param policies une façon de jouer par identifiant de joueur ; les autres jouent au hasard
     * @param maxSteps garde-fou contre une boucle infinie
     */
    public GameState playUntil(GameState start, Map<String, Policy> policies, Random random,
                               int maxSteps, Predicate<GameState> stop) {
        GameState state = start;
        int steps = 0;
        while (state.phase() != GamePhase.FINISHED && !stop.test(state)) {
            if (steps >= maxSteps) {
                throw new IllegalStateException("Simulation trop longue (plus de " + maxSteps + " coups).");
            }
            String current = state.currentPlayerId();
            Policy policy = policies.getOrDefault(current, RANDOM_LEGAL);
            Move move = policy.choose(state, current, random);
            state = engine.applyMove(state, current, move, random);
            steps++;
        }
        return state;
    }

    public GameState playUntilFinished(GameState start, Map<String, Policy> policies, Random random, int maxSteps) {
        return playUntil(start, policies, random, maxSteps, s -> false);
    }
}
