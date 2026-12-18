package fr.miage.skull.game.style;

import fr.miage.skull.game.ai.PlayerStyle;
import fr.miage.skull.game.engine.GamePhase;
import fr.miage.skull.game.engine.GameState;
import fr.miage.skull.game.engine.Move;
import fr.miage.skull.game.engine.MoveType;
import fr.miage.skull.game.engine.PlayerState;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class StyleRecorderTest {

    private final StyleRecorder recorder =
            new StyleRecorder(mock(PlayerStyleRepository.class), mock(PlatformTransactionManager.class));

    private static PlayerState player(String id, int points, int lost) {
        return new PlayerState(id, "J" + id, false, List.of(), List.of(), List.of(), lost, points, false, false);
    }

    private static GameState state(GamePhase phase, int bid, String challenger, PlayerState... players) {
        return new GameState(phase, List.of(players), "1", challenger, bid, 0, null, 1, "1", List.of());
    }

    @Test
    void surencherirEtSeRetirer_pendantLesEncheres() {
        GameState bidding = state(GamePhase.BIDDING, 2, "2", player("1", 0, 0), player("2", 0, 0));

        recorder.observe(bidding, "1", new Move(MoveType.BID, null, 5, null), bidding);   // hausse de 3
        recorder.observe(bidding, "1", new Move(MoveType.PASS, null, null, null), bidding);

        StyleRecorder.Tally t = recorder.tally("1");
        assertEquals(2, t.decisions);
        assertEquals(1, t.raises);
        assertEquals(3, t.raiseTotal);
        assertEquals(1, t.withdraws);
    }

    @Test
    void defiRate_compteUneEnchereperdue_defiReussi_uneEnchereGagnee() {
        GameState before = state(GamePhase.CHALLENGE, 2, "1", player("1", 0, 0), player("2", 0, 0));
        GameState lost = state(GamePhase.TURN_ACTION, 0, null, player("1", 0, 1), player("2", 0, 0));
        GameState won = state(GamePhase.TURN_ACTION, 0, null, player("1", 1, 0), player("2", 0, 0));
        Move reveal = new Move(MoveType.REVEAL, null, null, "2");

        recorder.observe(before, "1", reveal, lost);
        recorder.observe(before, "1", reveal, won);

        StyleRecorder.Tally t = recorder.tally("1");
        assertEquals(2, t.resolved);
        assertEquals(1, t.lost);
    }

    @Test
    void coupSansRapportAvecLesEncheres_neChangeRien() {
        GameState turn = state(GamePhase.TURN_ACTION, 0, null, player("1", 0, 0), player("2", 0, 0));
        recorder.observe(turn, "1", new Move(MoveType.PLACE_DISC, null, null, null), turn);
        assertEquals(0, recorder.tally("1").decisions);
    }

    @Test
    void entite_calculeLesTauxDuStyle() {
        PlayerStyleEntity entity = new PlayerStyleEntity(42L);
        StyleRecorder.Tally t = new StyleRecorder.Tally();
        t.decisions = 10;
        t.withdraws = 4;
        t.raises = 6;
        t.raiseTotal = 9;
        t.resolved = 5;
        t.lost = 2;

        entity.addGame(t);
        entity.addGame(t);
        PlayerStyle style = entity.toStyle();

        assertEquals(2, style.gamesPlayed());
        assertEquals(0.4, style.bluffRate(), 1e-9);
        assertEquals(0.4, style.withdrawRate(), 1e-9);
        assertEquals(1.5, style.averageRaise(), 1e-9);
    }

    @Test
    void entiteVide_tauxAZero() {
        PlayerStyle style = new PlayerStyleEntity(1L).toStyle();
        assertEquals(0, style.gamesPlayed());
        assertEquals(0.0, style.bluffRate());
    }
}
