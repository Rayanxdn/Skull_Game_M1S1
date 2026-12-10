package fr.miage.skull.game.engine;

import java.util.ArrayList;
import java.util.List;

/**
 * Liste les coups que le moteur accepte pour un joueur dans un état donné.
 * Classe sans état : elle ne modifie rien et ne dépend pas de Spring.
 * Elle sert aux simulations (IA, tournoi) ; les règles restent codées dans SkullGameEngine.
 */
public final class LegalMoves {

    private LegalMoves() {
    }

    public static List<Move> of(GameState state, String playerId) {
        if (state == null || playerId == null
                || state.phase() == GamePhase.FINISHED
                || !playerId.equals(state.currentPlayerId())) {
            return List.of();
        }
        PlayerState player = state.player(playerId).orElse(null);
        if (player == null || player.eliminated()) {
            return List.of();
        }

        List<Move> moves = new ArrayList<>();
        switch (state.phase()) {
            case INITIAL_PLACEMENT -> addPlacements(moves, player);
            case TURN_ACTION -> {
                addPlacements(moves, player);
                addBids(moves, 1, state.discsOnTable());
            }
            case BIDDING -> {
                addBids(moves, state.currentBid() + 1, state.discsOnTable());
                moves.add(new Move(MoveType.PASS, null, null, null));
            }
            case CHALLENGE -> addReveals(moves, state, player);
            default -> {
            }
        }
        return List.copyOf(moves);
    }

    /** Un coup par type de disque encore en main. */
    private static void addPlacements(List<Move> moves, PlayerState player) {
        for (DiscType type : DiscType.values()) {
            if (player.hand().contains(type)) {
                moves.add(new Move(MoveType.PLACE_DISC, type, null, null));
            }
        }
    }

    private static void addBids(List<Move> moves, int minimum, int maximum) {
        for (int amount = minimum; amount <= maximum; amount++) {
            moves.add(new Move(MoveType.BID, null, amount, null));
        }
    }

    /** Pendant le défi : sa propre pile d'abord, puis celles des autres. */
    private static void addReveals(List<Move> moves, GameState state, PlayerState player) {
        if (!player.stack().isEmpty()) {
            moves.add(new Move(MoveType.REVEAL, null, null, player.playerId()));
            return;
        }
        for (PlayerState other : state.players()) {
            if (!other.stack().isEmpty()) {
                moves.add(new Move(MoveType.REVEAL, null, null, other.playerId()));
            }
        }
    }
}
