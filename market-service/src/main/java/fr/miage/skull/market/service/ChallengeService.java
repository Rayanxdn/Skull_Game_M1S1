
package fr.miage.skull.market.service;

import fr.miage.skull.market.domain.Challenge;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ChallengeService {

    public static final Duration TTL = Duration.ofSeconds(60);

    private final Map<UUID, Challenge> challenges =
            new ConcurrentHashMap<>();

    private final SecureRandom random = new SecureRandom();

    public Challenge create(Long playerId, String themeCode) {

        int a = random.nextInt(90) + 10;
        int b = random.nextInt(90) + 10;

        String operation;
        int result;

        switch (random.nextInt(8)) {

            // Addition
            case 0 -> {
                operation = a + " + " + b;
                result = a + b;
            }

            // Soustraction
            case 1 -> {
                operation = (a + b) + " - " + b;
                result = a;
            }

            // Multiplication
            case 2 -> {
                int c = random.nextInt(8) + 2;
                operation = a + " x " + c;
                result = a * c;
            }

            // Division exacte
            case 3 -> {
                int divisor = random.nextInt(8) + 2;
                int quotient = random.nextInt(19) + 2;

                operation = (divisor * quotient)
                        + " / " + divisor;

                result = quotient;
            }

            // Priorité opératoire
            case 4 -> {
                int c = random.nextInt(8) + 2;
                int d = random.nextInt(8) + 2;

                operation = a + " + " + c + " x " + d;
                result = a + c * d;
            }

            // Calcul avec parenthèses
            case 5 -> {
                int c = random.nextInt(10) + 1;
                int d = random.nextInt(8) + 2;

                operation = "(" + a + " + " + c + ") x " + d;
                result = (a + c) * d;
            }

            // Nombre manquant
            case 6 -> {
                operation = "? + " + b + " = " + (a + b);
                result = a;
            }

            // Suite géométrique
            default -> {
                int first = random.nextInt(5) + 1;
                int ratio = random.nextInt(2) + 2;

                int second = first * ratio;
                int third = second * ratio;
                int fourth = third * ratio;

                operation = first + ", "
                        + second + ", "
                        + third + ", "
                        + fourth + ", ?";

                result = fourth * ratio;
            }
        }

        Challenge ch = new Challenge(
                playerId,
                themeCode,
                operation,
                result,
                Instant.now().plus(TTL)
        );

        challenges.put(ch.getId(), ch);

        return ch;
    }

    /**
     * Récupère le défi et le retire : usage unique.
     * 404 inconnu, 403 autre joueur, 410 expiré.
     */
    public Challenge consume(UUID id, Long callerId) {

        Challenge ch = challenges.get(id);

        if (ch == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Défi inconnu"
            );
        }

        if (!ch.getPlayerId().equals(callerId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Ce défi appartient à un autre joueur"
            );
        }

        if (!challenges.remove(id, ch)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Défi inconnu"
            );
        }

        if (!Instant.now().isBefore(ch.getExpiresAt())) {
            throw new ResponseStatusException(
                    HttpStatus.GONE,
                    "Défi expiré"
            );
        }

        return ch;
    }

    @Scheduled(fixedRate = 60_000)
    void purgeExpired() {

        Instant limit = Instant.now().minusSeconds(120);

        challenges.values().removeIf(
                c -> c.getExpiresAt().isBefore(limit)
        );
    }
}
