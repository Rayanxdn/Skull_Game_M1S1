package fr.miage.skull.game.ai;

import fr.miage.skull.game.engine.DiscType;
import fr.miage.skull.game.engine.GamePhase;
import fr.miage.skull.game.engine.GameState;
import fr.miage.skull.game.engine.Move;
import fr.miage.skull.game.engine.MoveType;
import fr.miage.skull.game.engine.PlayerState;
import fr.miage.skull.game.engine.Simulator;

import java.util.List;
import java.util.Random;

/**
 * L'IA du sujet sous forme de politique pour le simulateur : mêmes choix que dans GameService
 * (pose au hasard au départ, défi sur sa propre pile d'abord, StandardAiStrategy sinon).
 * Sans Spring ni base de données.
 */
public final class StandardPolicy implements Simulator.Policy {

    private final AiStrategy strategy;

    public StandardPolicy() {
        this(new StandardAiStrategy());
    }

    public StandardPolicy(AiStrategy strategy) {
        this.strategy = strategy;
    }

    @Override
    public Move choose(GameState state, String playerId, Random random) {
        PlayerState me = state.player(playerId)
                .orElseThrow(() -> new IllegalStateException("Joueur inconnu : " + playerId));

        if (state.phase() == GamePhase.INITIAL_PLACEMENT) {
            DiscType chosen = me.hand().get(random.nextInt(me.hand().size()));
            return new Move(MoveType.PLACE_DISC, chosen, null, null);
        }
        if (state.phase() == GamePhase.CHALLENGE) {
            if (!me.stack().isEmpty()) {
                return new Move(MoveType.REVEAL, null, null, playerId);
            }
            List<PlayerState> targets = state.players().stream()
                    .filter(p -> !p.playerId().equals(playerId) && !p.stack().isEmpty())
                    .toList();
            if (targets.isEmpty()) {
                throw new IllegalStateException("Aucune pile à retourner pendant le défi.");
            }
            return new Move(MoveType.REVEAL, null, null, targets.get(random.nextInt(targets.size())).playerId());
        }
        return toMove(strategy.decide(viewOf(state, me), random));
    }

    /** Ce que le joueur a le droit de voir : ses disques et l'enchère, jamais les piles des autres. */
    public static AiView viewOf(GameState state, PlayerState me) {
        int onTable = state.players().stream().mapToInt(p -> p.stack().size()).sum();
        return new AiView(me.hand().stream().map(StandardPolicy::toDisc).toList(),
                me.stack().stream().map(StandardPolicy::toDisc).toList(),
                state.currentBid(), onTable);
    }

    public static Move toMove(AiAction action) {
        return switch (action) {
            case AiAction.PlaceDisc place -> new Move(MoveType.PLACE_DISC, toDiscType(place.disc()), null, null);
            case AiAction.Bid bid -> new Move(MoveType.BID, null, bid.amount(), null);
            case AiAction.Withdraw ignored -> new Move(MoveType.PASS, null, null, null);
        };
    }

    public static AiAction toAction(Move move) {
        return switch (move.type()) {
            case PLACE_DISC -> new AiAction.PlaceDisc(toDisc(move.discType()));
            case BID -> new AiAction.Bid(move.bidAmount());
            default -> new AiAction.Withdraw();
        };
    }

    static Disc toDisc(DiscType type) {
        return type == DiscType.SKULL ? Disc.SKULL : Disc.FLOWER;
    }

    static DiscType toDiscType(Disc disc) {
        return disc == Disc.SKULL ? DiscType.SKULL : DiscType.FLOWER;
    }
}
