package fr.miage.skull.frontend.web;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Petites lectures dans la réponse du game-service (une Map JSON), communes aux pages du jeu.
 * Rappel : un siège (participantId) n'est pas un compte (playerId).
 */
public final class GameViews {

    public static final Map<String, String> THEME_LABELS = Map.ofEntries(
            Map.entry("CLASSIC", "Classique"),
            Map.entry("MUERTOS", "Día de los Muertos"),
            Map.entry("CELTIQUE", "Celtique"),
            Map.entry("NEON", "Néon"),
            Map.entry("SAMOURAI", "Samouraï"),
            Map.entry("GOTHIQUE", "Gothique"),
            Map.entry("PHARAON", "Pharaon"),
            Map.entry("VIKING", "Viking"),
            Map.entry("ZELLIGE", "Zellige"),
            Map.entry("MAYA", "Maya"),
            Map.entry("KENTE", "Kente"),
            Map.entry("RANGOLI", "Rangoli"),
            Map.entry("OLYMPE", "Olympe"),
            Map.entry("PORCELAINE", "Porcelaine"),
            Map.entry("PERSAN", "Persan")
    );

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.of("Europe/Paris"));

    private GameViews() {
    }

    /**
     * Retourne le dossier graphique du thème.
     * Utilise le thème classique si le motif est absent ou inconnu.
     */
    public static String themeFolder(Object value) {
        String code = String.valueOf(value)
                .trim()
                .toUpperCase(java.util.Locale.ROOT);

        return THEME_LABELS.containsKey(code)
                ? code.toLowerCase(java.util.Locale.ROOT)
                : "classic";
    }

    public static Long asLong(Object value) {
        return value instanceof Number n ? n.longValue() : null;
    }

    public static int asInt(Object value) {
        return value instanceof Number n ? n.intValue() : 0;
    }

    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> players(Map<String, Object> game) {
        return game.get("players") instanceof List<?> list ? (List<Map<String, Object>>) list : List.of();
    }

    /** Le siège du joueur connecté, s'il joue encore lui-même (pas remplacé par une IA). */
    public static Map<String, Object> seatOf(Map<String, Object> game, Long playerId) {
        return players(game).stream()
                .filter(p -> !Boolean.TRUE.equals(p.get("ai")) && playerId != null && playerId.equals(asLong(p.get("playerId"))))
                .findFirst()
                .orElse(null);
    }

    /** Vrai si ce compte a occupé un siège de la partie, même s'il l'a quittée en cours de route. */
    public static boolean tookPart(Map<String, Object> game, Long playerId) {
        return players(game).stream().anyMatch(p -> playerId != null && playerId.equals(asLong(p.get("playerId"))));
    }

    public static Map<String, Object> seatOfAccount(Map<String, Object> game, Long playerId) {
        return players(game).stream()
                .filter(p -> playerId != null && playerId.equals(asLong(p.get("playerId"))))
                .findFirst()
                .orElse(null);
    }

    public static String creatorName(Map<String, Object> game) {
        Long creator = asLong(game.get("creatorId"));
        return players(game).stream()
                .filter(p -> creator != null && creator.equals(asLong(p.get("playerId"))))
                .map(p -> String.valueOf(p.get("displayName")))
                .findFirst()
                .orElse("?");
    }

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("Europe/Paris"));

    /** Date et heure de Paris ; une date sans fuseau est lue comme de l'UTC (heure des conteneurs). */
    public static String dateTime(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value);
        try {
            return DATE_TIME.format(Instant.parse(text));
        } catch (Exception e) {
            try {
                return DATE_TIME.format(LocalDateTime.parse(text).toInstant(ZoneOffset.UTC));
            } catch (Exception ignored) {
                return "";
            }
        }
    }

    public static String date(Object isoInstant) {
        try {
            return DATE.format(Instant.parse(String.valueOf(isoInstant)));
        } catch (Exception e) {
            return "";
        }
    }
}
