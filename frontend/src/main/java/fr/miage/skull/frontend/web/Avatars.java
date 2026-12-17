package fr.miage.skull.frontend.web;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Avatars proposés par la page « Mon compte » : un emblème et une couleur (ex. owl-brass).
 * Cette liste sert à l'affichage ; le player-service refuse toute autre valeur.
 */
public final class Avatars {

    public static final Map<String, String> EMBLEMS = ordered(
            "owl", "Chouette", "fox", "Renard", "compass", "Rose des vents",
            "mask", "Masque", "crown", "Couronne", "astrolabe", "Astrolabe");

    public static final Map<String, String> TONES = ordered(
            "brass", "Laiton", "sky", "Ciel", "emerald", "Émeraude",
            "coral", "Corail", "amber", "Ambre", "ivory", "Ivoire");

    /** Choix coché tant que le joueur n'a pas d'avatar. */
    public static final Map<String, String> DEFAULT = Map.of("emblem", "owl", "tone", "brass");

    private Avatars() {
    }

    /** « owl-brass » → emblem et tone ; null si la valeur est absente ou hors de la liste. */
    public static Map<String, String> parse(Object avatar) {
        if (avatar == null) {
            return null;
        }
        String[] parts = avatar.toString().split("-", -1);
        if (parts.length != 2 || !EMBLEMS.containsKey(parts[0]) || !TONES.containsKey(parts[1])) {
            return null;
        }
        return Map.of("emblem", parts[0], "tone", parts[1]);
    }

    private static Map<String, String> ordered(String... idsAndLabels) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < idsAndLabels.length; i += 2) {
            map.put(idsAndLabels[i], idsAndLabels[i + 1]);
        }
        return Collections.unmodifiableMap(map);
    }
}
