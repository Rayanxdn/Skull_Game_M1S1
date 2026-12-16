package fr.miage.skull.market.domain;


import java.time.Instant;
import java.util.UUID;

/**
 * Défi arithmétique généré par le serveur.
 * La réponse attendue n'est JAMAIS exposée : aucun DTO ne la contient.
 */
public final class Challenge {
    private final UUID id = UUID.randomUUID();
    private final Long playerId;
    private final String themeCode;
    private final String operation;
    private final int expectedAnswer;
    private final Instant expiresAt;

    public Challenge(Long playerId, String themeCode, String operation, int expectedAnswer, Instant expiresAt) {
        this.playerId = playerId;
        this.themeCode = themeCode;
        this.operation = operation;
        this.expectedAnswer = expectedAnswer;
        this.expiresAt = expiresAt;
    }

    public UUID getId() { return id; }
    public Long getPlayerId() { return playerId; }
    public String getThemeCode() { return themeCode; }
    public String getOperation() { return operation; }
    public int getExpectedAnswer() { return expectedAnswer; }
    public Instant getExpiresAt() { return expiresAt; }

    @Override
    public String toString() { // pas de fuite de la réponse dans les logs
        return "Challenge[" + id + ", theme=" + themeCode + "]";
    }
}
