package fr.miage.skull.game.service;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Motifs tirés au hasard (sujet : « choisis ou définis aléatoirement », deux joueurs peuvent avoir les mêmes). */
class ThemesTest {

    @Test
    void tirage_resteDansLaListeEtLesTroisMotifsSortent() {
        Random random = new Random(42);
        Set<String> seen = new HashSet<>();

        for (int i = 0; i < 300; i++) {
            String theme = Themes.random(random);
            assertTrue(Themes.isKnown(theme), theme);
            seen.add(theme);
        }

        assertEquals(new HashSet<>(Themes.BASE), seen);
    }

    @Test
    void deuxTiragesPeuventDonnerLeMemeMotif() {
        Random random = new Random(1);
        boolean sameFound = false;
        String previous = Themes.random(random);
        for (int i = 0; i < 100 && !sameFound; i++) {
            String next = Themes.random(random);
            sameFound = next.equals(previous);
            previous = next;
        }

        assertTrue(sameFound);
    }

    @Test
    void motifInconnu_refuse() {
        assertFalse(Themes.isKnown("ROSE"));
    }
}
