package fr.miage.skull.frontend.web;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests unitaires de GameViews : lectures dans la réponse JSON du game-service (aucun serveur nécessaire). */
class GameViewsTest {

    // Un siège humain (joueur 10), un siège repris par une IA (compte 20), un siège d'IA pure (sans compte).
    private final Map<String, Object> humain = Map.of("playerId", 10, "displayName", "Alice", "ai", false);
    private final Map<String, Object> remplace = Map.of("playerId", 20, "displayName", "Bob", "ai", true);
    private final Map<String, Object> ia = Map.of("displayName", "IA 1", "ai", true);
    private final Map<String, Object> partie = Map.of(
            "creatorId", 10,
            "players", List.of(humain, remplace, ia));

    @Test
    void asLongConvertitUnNombreEtRendNullSinon() {
        assertEquals(5L, GameViews.asLong(5));
        assertEquals(7L, GameViews.asLong(7L));
        assertNull(GameViews.asLong(null));
        assertNull(GameViews.asLong("5"));
    }

    @Test
    void asIntConvertitUnNombreEtRendZeroSinon() {
        assertEquals(4, GameViews.asInt(4L));
        assertEquals(0, GameViews.asInt(null));
        assertEquals(0, GameViews.asInt("quatre"));
    }

    @Test
    void playersRendLaListeOuUneListeVide() {
        assertEquals(3, GameViews.players(partie).size());
        assertTrue(GameViews.players(Map.of()).isEmpty());
        assertTrue(GameViews.players(Map.of("players", "pas une liste")).isEmpty());
    }

    @Test
    void seatOfTrouveLeSiegeDuJoueurHumain() {
        assertSame(humain, GameViews.seatOf(partie, 10L));
    }

    @Test
    void seatOfIgnoreUnSiegeRepris_ParUneIA() {
        // le joueur 20 a quitté la partie : son siège est tenu par une IA, il ne joue plus lui-même
        assertNull(GameViews.seatOf(partie, 20L));
    }

    @Test
    void seatOfRendNullPourUnInconnuOuUnIdentifiantAbsent() {
        assertNull(GameViews.seatOf(partie, 99L));
        assertNull(GameViews.seatOf(partie, null));
    }

    @Test
    void tookPartResteVraiMemeSiLeJoueurAQuitte() {
        assertTrue(GameViews.tookPart(partie, 10L));
        assertTrue(GameViews.tookPart(partie, 20L));
        assertFalse(GameViews.tookPart(partie, 99L));
        assertFalse(GameViews.tookPart(partie, null));
    }

    @Test
    void seatOfAccountRetrouveLeSiegeMemeRepris_ParUneIA() {
        assertSame(remplace, GameViews.seatOfAccount(partie, 20L));
        assertNull(GameViews.seatOfAccount(partie, 99L));
    }

    @Test
    void creatorNameRendLeNomDuCreateurOuUnPointDInterrogation() {
        assertEquals("Alice", GameViews.creatorName(partie));
        assertEquals("?", GameViews.creatorName(Map.of("creatorId", 99, "players", List.of(humain))));
        assertEquals("?", GameViews.creatorName(Map.of("players", List.of(humain))));
    }

    @Test
    void dateAfficheJourMoisAnneeALHeureDeParis() {
        assertEquals("28/11/2026", GameViews.date("2026-11-28T10:15:30Z"));
        // 23 h 30 UTC = 00 h 30 le lendemain à Paris (heure d'hiver)
        assertEquals("29/11/2026", GameViews.date("2026-11-28T23:30:00Z"));
    }

    @Test
    void dateRendUneChaineVideSiLeFormatEstInvalide() {
        assertEquals("", GameViews.date("pas une date"));
        assertEquals("", GameViews.date(null));
    }

    @Test
    void lesTroisMotifsOntUnLibelle() {
        assertEquals(3, GameViews.THEME_LABELS.size());
        assertEquals("Classique", GameViews.THEME_LABELS.get("CLASSIC"));
        assertEquals("Celtique", GameViews.THEME_LABELS.get("CELTIQUE"));
    }
}
