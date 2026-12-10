package fr.miage.skull.game.engine;

import fr.miage.skull.game.exception.IllegalMoveException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class LegalMovesTest {

    private final SkullGameEngine engine = new SkullGameEngine();

    private GameState start() {
        return engine.initGame(List.of(
                new GameEngine.PlayerSetup("a", "A", false),
                new GameEngine.PlayerSetup("b", "B", false),
                new GameEngine.PlayerSetup("c", "C", false)));
    }

    private static Move place(DiscType type) {
        return new Move(MoveType.PLACE_DISC, type, null, null);
    }

    private static Move bid(int amount) {
        return new Move(MoveType.BID, null, amount, null);
    }

    private static Move pass() {
        return new Move(MoveType.PASS, null, null, null);
    }

    private static Move reveal(String target) {
        return new Move(MoveType.REVEAL, null, null, target);
    }

    private GameState play(GameState state, String playerId, Move move) {
        return engine.applyMove(state, playerId, move, new Random(1));
    }

    /** a, b et c posent une fleur ; a est en phase d'actions (3 disques sur la table). */
    private GameState apresPlacements() {
        GameState s = start();
        s = play(s, "a", place(DiscType.FLOWER));
        s = play(s, "b", place(DiscType.FLOWER));
        return play(s, "c", place(DiscType.FLOWER));
    }

    @Test
    void debutDeManche_poserUneFleurOuLeCrane() {
        List<Move> moves = LegalMoves.of(start(), "a");

        assertEquals(2, moves.size());
        assertTrue(moves.contains(place(DiscType.FLOWER)));
        assertTrue(moves.contains(place(DiscType.SKULL)));
    }

    @Test
    void horsDeSonTour_aucunCoup() {
        assertTrue(LegalMoves.of(start(), "b").isEmpty());
    }

    @Test
    void joueurInconnu_aucunCoup() {
        assertTrue(LegalMoves.of(start(), "zzz").isEmpty());
    }

    @Test
    void phaseDActions_poserOuEncherirJusquAuMaximum() {
        List<Move> moves = LegalMoves.of(apresPlacements(), "a");

        assertTrue(moves.contains(place(DiscType.FLOWER)));
        assertTrue(moves.containsAll(List.of(bid(1), bid(2), bid(3))));
        assertFalse(moves.contains(bid(4)));
    }

    @Test
    void enchereAuDessusDuMaximum_nEstPasProposeeEtEstRefuseeParLeMoteur() {
        GameState state = apresPlacements();

        assertFalse(LegalMoves.of(state, "a").contains(bid(4)));
        assertThrows(IllegalMoveException.class, () -> play(state, "a", bid(4)));
    }

    @Test
    void enchereEnCours_surencherirOuSeRetirer() {
        GameState state = play(apresPlacements(), "a", bid(2));

        List<Move> moves = LegalMoves.of(state, "b");

        assertEquals(2, moves.size());
        assertTrue(moves.contains(bid(3)));
        assertTrue(moves.contains(pass()));
    }

    @Test
    void defi_sapilePropreEnPremierPuisCellesDesAutres() {
        GameState state = play(apresPlacements(), "a", bid(2));
        state = play(state, "b", bid(3));   // enchère maximale : le défi commence, b doit retourner

        assertEquals(List.of(reveal("b")), LegalMoves.of(state, "b"));

        state = play(state, "b", reveal("b"));
        List<Move> moves = LegalMoves.of(state, "b");

        assertEquals(2, moves.size());
        assertTrue(moves.contains(reveal("a")));
        assertTrue(moves.contains(reveal("c")));
    }

    @Test
    void toutCoupPropose_estAccepteParLeMoteur_surUnePartieComplete() {
        Random random = new Random(42);
        GameState state = start();
        int steps = 0;
        while (state.phase() != GamePhase.FINISHED && steps < 5000) {
            String current = state.currentPlayerId();
            List<Move> legal = LegalMoves.of(state, current);
            assertFalse(legal.isEmpty(), "aucun coup proposé à " + current);
            for (Move move : legal) {
                GameState snapshot = state;
                assertDoesNotThrow(() -> engine.applyMove(snapshot, current, move, new Random(1)), move.toString());
            }
            state = engine.applyMove(state, current, legal.get(random.nextInt(legal.size())), random);
            steps++;
        }
        assertEquals(GamePhase.FINISHED, state.phase());
    }
}
