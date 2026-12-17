package fr.miage.skull.frontend.web;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AvatarsTest {

    @Test
    void parse_valeurDeLaListe() {
        assertEquals(Map.of("emblem", "owl", "tone", "brass"), Avatars.parse("owl-brass"));
    }

    @Test
    void parse_horsListe_donneNull() {
        for (String value : new String[]{"", "owl", "owl-", "dragon-brass", "owl-pink", "owl-brass-x", "<b>-sky"}) {
            assertNull(Avatars.parse(value), value);
        }
        assertNull(Avatars.parse(null));
    }
}
