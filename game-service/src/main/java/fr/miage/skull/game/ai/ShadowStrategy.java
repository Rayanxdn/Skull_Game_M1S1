package fr.miage.skull.game.ai;

import fr.miage.skull.game.engine.DiscType;
import fr.miage.skull.game.engine.GameEngine;
import fr.miage.skull.game.engine.GamePhase;
import fr.miage.skull.game.engine.GameState;
import fr.miage.skull.game.engine.LegalMoves;
import fr.miage.skull.game.engine.Move;
import fr.miage.skull.game.engine.MoveType;
import fr.miage.skull.game.engine.PlayerState;
import fr.miage.skull.game.engine.Simulator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;

/**
 * « Joueur de l'ombre » : imagine des disques cachés compatibles avec ce qu'on voit à la table
 * et avec le style de l'adversaire, simule la fin de la manche pour chaque coup possible,
 * puis choisit le coup qui rapporte le plus. Elle ne lit jamais le contenu des piles des autres :
 * seules les tailles, les disques perdus et les disques déjà retournés comptent.
 * Elle a un temps limite ; au-delà, ou en cas d'erreur, l'appelant se rabat sur l'IA standard.
 * Sans Spring ni base de données.
 */
public class ShadowStrategy {

    /** Le coup choisi, avec une phrase d'explication pour l'écran de jeu. */
    public record Decision(Move move, AiAction action, String explanation, int simulations, double score) {
    }

    private static final int STARTING_DISCS = 4;          // 3 fleurs + 1 crâne
    private static final double DEFAULT_BLUFF = 0.25;     // style inconnu
    private static final long MIN_GAMES_FOR_STYLE = 3;
    private static final int MIN_HYPOTHESES = 10;         // en dessous, trop peu fiable : repli
    private static final int MAX_STEPS = 400;

    private final Simulator simulator;
    private final GameEngine engine;
    private final Function<String, Optional<PlayerStyle>> styleOf;
    private final long budgetNanos;
    private final int maxHypotheses;
    private final Simulator.Policy playPolicy = new StandardPolicy();

    /**
     * @param engine        moteur de règles (celui des simulations, jamais celui qui observe les vraies parties)
     * @param styleOf       style appris d'un joueur, par identifiant de siège
     * @param budgetMillis  temps maximum pour une décision
     * @param maxHypotheses nombre maximum de mains cachées imaginées
     */
    public ShadowStrategy(GameEngine engine, Function<String, Optional<PlayerStyle>> styleOf,
                          long budgetMillis, int maxHypotheses) {
        this.engine = engine;
        this.simulator = new Simulator(engine);
        this.styleOf = styleOf;
        this.budgetNanos = budgetMillis * 1_000_000L;
        this.maxHypotheses = maxHypotheses;
    }

    /** Décide, ou se rabat sur {@code fallback} si le budget est dépassé, si l'IA n'a pas de choix ou en cas d'erreur. */
    public AiAction decideOrFallback(GameState state, String me, AiView view, Random random, AiStrategy fallback) {
        try {
            Optional<Decision> decision = decide(state, me, random);
            if (decision.isPresent()) {
                return decision.get().action();
            }
        } catch (RuntimeException ignored) {
            // un souci dans l'option ne doit jamais bloquer la partie
        }
        return fallback.decide(view, random);
    }

    public Optional<Decision> decide(GameState state, String me, Random random) {
        long deadline = System.nanoTime() + budgetNanos;
        if (state.phase() != GamePhase.TURN_ACTION && state.phase() != GamePhase.BIDDING) {
            return Optional.empty();
        }
        PlayerState self = state.player(me).orElse(null);
        if (self == null || !me.equals(state.currentPlayerId())) {
            return Optional.empty();
        }
        List<Move> candidates = candidates(state, self);
        if (candidates.size() < 2) {
            return Optional.empty();
        }

        Random rnd = new Random(random.nextLong());
        String bidder = state.phase() == GamePhase.BIDDING && state.challengerId() != null
                && !state.challengerId().equals(me) ? state.challengerId() : null;
        double bluff = bidder == null ? 0 : bluffRate(bidder);

        double[] weightedSum = new double[candidates.size()];
        double totalWeight = 0;
        int done = 0;
        while (done < maxHypotheses && System.nanoTime() < deadline) {
            GameState world = imagine(state, me, rnd);
            long seed = rnd.nextLong();
            double[] scores = new double[candidates.size()];
            boolean complete = true;
            for (int i = 0; i < candidates.size(); i++) {
                if (System.nanoTime() >= deadline) {
                    complete = false;
                    break;
                }
                scores[i] = evaluate(world, me, candidates.get(i), new Random(seed));
            }
            if (!complete) {
                break;
            }
            double weight = 1.0;
            if (bidder != null) {
                boolean skull = world.player(bidder).map(p -> p.stack().contains(DiscType.SKULL)).orElse(false);
                weight = Math.max(0.02, skull ? bluff : 1.0 - bluff);
            }
            for (int i = 0; i < scores.length; i++) {
                weightedSum[i] += weight * scores[i];
            }
            totalWeight += weight;
            done++;
        }
        if (done < MIN_HYPOTHESES) {
            return Optional.empty();
        }

        int best = 0;
        for (int i = 1; i < candidates.size(); i++) {
            if (weightedSum[i] > weightedSum[best]) {
                best = i;
            }
        }
        double mean = weightedSum[best] / totalWeight;
        Move move = candidates.get(best);
        return Optional.of(new Decision(move, StandardPolicy.toAction(move),
                explain(state, bidder, bluff, move, done, mean), done, mean));
    }

    /** Peu de coups à comparer : poser une fleur ou un crâne, quelques enchères autour de sa pile, se retirer. */
    private List<Move> candidates(GameState state, PlayerState self) {
        List<Move> legal = LegalMoves.of(state, self.playerId());
        Set<Integer> amounts = new LinkedHashSet<>();
        int lowest = Integer.MAX_VALUE;
        for (Move m : legal) {
            if (m.type() == MoveType.BID) {
                lowest = Math.min(lowest, m.bidAmount());
            }
        }
        if (lowest != Integer.MAX_VALUE) {
            int own = self.stack().size();
            for (int a : new int[]{lowest, own, own + 1, own + 2}) {
                amounts.add(a);
            }
        }
        List<Move> out = new ArrayList<>();
        for (Move m : legal) {
            if (m.type() == MoveType.PLACE_DISC) {
                out.add(m);
            }
        }
        for (int a : amounts) {
            for (Move m : legal) {
                if (m.type() == MoveType.BID && m.bidAmount() == a) {
                    out.add(m);
                }
            }
        }
        for (Move m : legal) {
            if (m.type() == MoveType.PASS) {
                out.add(m);
            }
        }
        return out;
    }

    /**
     * Imagine une main cachée pour chaque adversaire. On ne regarde que des informations publiques :
     * le nombre de disques cachés, le nombre de disques perdus et les disques déjà retournés.
     */
    private GameState imagine(GameState state, String me, Random rnd) {
        List<PlayerState> players = new ArrayList<>();
        for (PlayerState p : state.players()) {
            if (p.playerId().equals(me)) {
                players.add(p);
                continue;
            }
            int stackSize = p.stack().size();
            int hidden = stackSize + p.hand().size();
            boolean skullAlreadyShown = p.revealed().contains(DiscType.SKULL);
            double skullStillThere = 1.0 - p.lostDiscsCount() / (double) STARTING_DISCS;
            boolean hasSkull = hidden > 0 && !skullAlreadyShown && rnd.nextDouble() < skullStillThere;
            List<DiscType> discs = new ArrayList<>();
            for (int i = 0; i < hidden; i++) {
                discs.add(DiscType.FLOWER);
            }
            if (hasSkull) {
                discs.set(rnd.nextInt(hidden), DiscType.SKULL);
            }
            players.add(new PlayerState(p.playerId(), p.displayName(), p.isAi(),
                    new ArrayList<>(discs.subList(stackSize, hidden)), new ArrayList<>(discs.subList(0, stackSize)),
                    p.revealed(), p.lostDiscsCount(), p.points(), p.passedInRound(), p.eliminated()));
        }
        return state.withPlayers(players);
    }

    /** Joue le coup, puis la fin de la manche avec l'IA standard pour tout le monde ; note le résultat pour soi. */
    private double evaluate(GameState world, String me, Move move, Random rnd) {
        PlayerState before = world.player(me).orElseThrow();
        int round = world.roundNumber();
        GameState after = engine.applyMove(world, me, move, rnd);
        Map<String, Simulator.Policy> policies = new HashMap<>();
        for (PlayerState p : after.players()) {
            policies.put(p.playerId(), playPolicy);
        }
        GameState end = simulator.playUntil(after, policies, rnd, MAX_STEPS, s -> s.roundNumber() != round);
        PlayerState now = end.player(me).orElse(before);
        double score = (now.points() - before.points()) - (now.lostDiscsCount() - before.lostDiscsCount());
        if (now.eliminated()) {
            score -= 1;
        }
        if (end.phase() == GamePhase.FINISHED && me.equals(end.winnerId())) {
            score += 2;
        }
        return score;
    }

    private double bluffRate(String participantId) {
        double rate = styleOf.apply(participantId)
                .filter(s -> s.gamesPlayed() >= MIN_GAMES_FOR_STYLE)
                .map(PlayerStyle::bluffRate)
                .orElse(DEFAULT_BLUFF);
        return Math.min(0.95, Math.max(0.05, rate));
    }

    private String explain(GameState state, String bidder, double bluff, Move move, int simulations, double mean) {
        StringBuilder text = new StringBuilder("Joueur de l'ombre : ").append(describe(move))
                .append(String.format(Locale.ROOT, " (%d simulations, gain moyen %.2f).", simulations, mean));
        if (bidder != null) {
            String name = state.player(bidder).map(PlayerState::displayName).orElse("l'adversaire");
            text.append(String.format(Locale.ROOT, " Elle pense que %s bluffe à %d %%.", name, Math.round(bluff * 100)));
        }
        return text.toString();
    }

    static String describe(Move move) {
        return switch (move.type()) {
            case PLACE_DISC -> move.discType() == DiscType.SKULL ? "pose un crâne" : "pose une fleur";
            case BID -> "enchérit à " + move.bidAmount();
            case PASS -> "se retire";
            default -> "joue";
        };
    }
}
