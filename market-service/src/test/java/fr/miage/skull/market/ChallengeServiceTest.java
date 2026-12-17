
package fr.miage.skull.market;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.miage.skull.market.domain.Challenge;
import fr.miage.skull.market.service.ChallengeService;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class ChallengeServiceTest {

    @Test
    @SuppressWarnings("unchecked")
    void expiredChallengeIs410() throws Exception {

        ChallengeService service = new ChallengeService();

        Long player = 1L;

        Challenge expired = new Challenge(
                player,
                "NEON",
                "1 + 1",
                2,
                Instant.now().minusSeconds(1)
        );

        Field f = ChallengeService.class
                .getDeclaredField("challenges");

        f.setAccessible(true);

        ((Map<UUID, Challenge>) f.get(service))
                .put(expired.getId(), expired);

        // Le défi expiré doit retourner 410
        assertThatThrownBy(
                () -> service.consume(expired.getId(), player)
        )
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode().value())
                                .isEqualTo(410)
                );

        // Le défi doit ensuite être supprimé
        assertThatThrownBy(
                () -> service.consume(expired.getId(), player)
        )
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode().value())
                                .isEqualTo(404)
                );
    }

    @Test
    void expiresInSixtySeconds() {

        Instant before = Instant.now();

        Challenge ch = new ChallengeService()
                .create(1L, "NEON");

        Instant after = Instant.now();

        assertThat(ch.getExpiresAt())
                .isBetween(
                        before.plusSeconds(60),
                        after.plusSeconds(60)
                );
    }

    @Test
    void challengeContainsCorrectPlayerAndTheme() {

        ChallengeService service = new ChallengeService();

        Challenge ch = service.create(12L, "NEON");

        assertThat(ch.getId()).isNotNull();
        assertThat(ch.getPlayerId()).isEqualTo(12L);
        assertThat(ch.getThemeCode()).isEqualTo("NEON");
        assertThat(ch.getOperation()).isNotBlank();
        assertThat(ch.getExpiresAt()).isAfter(Instant.now());
    }

    @Test
    void challengeCanOnlyBeConsumedOnce() {

        ChallengeService service = new ChallengeService();

        Challenge ch = service.create(1L, "NEON");

        Challenge consumed = service.consume(ch.getId(), 1L);

        assertThat(consumed.getId()).isEqualTo(ch.getId());

        assertThatThrownBy(
                () -> service.consume(ch.getId(), 1L)
        )
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode().value())
                                .isEqualTo(404)
                );
    }

    @Test
    void anotherPlayerCannotConsumeChallenge() {

        ChallengeService service = new ChallengeService();

        Challenge ch = service.create(1L, "NEON");

        // Le joueur 2 ne peut pas utiliser le défi du joueur 1
        assertThatThrownBy(
                () -> service.consume(ch.getId(), 2L)
        )
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode().value())
                                .isEqualTo(403)
                );

        // Le propriétaire peut toujours utiliser son défi
        Challenge consumed = service.consume(ch.getId(), 1L);

        assertThat(consumed.getPlayerId()).isEqualTo(1L);
    }


    @Test
    void generatedChallengesHavePositiveAnswers() {

        ChallengeService service = new ChallengeService();

        for (int i = 0; i < 500; i++) {

            Challenge ch = service.create(1L, "NEON");

            assertThat(ch.getOperation()).isNotBlank();

            assertThat(ch.getExpectedAnswer())
                    .isGreaterThan(0);

            service.consume(ch.getId(), 1L);
        }
    }


    @Test
    void generatedChallengesHaveUniqueIdentifiers() {

        ChallengeService service = new ChallengeService();

        java.util.Set<UUID> identifiers =
                new java.util.HashSet<>();

        for (int i = 0; i < 100; i++) {

            Challenge ch = service.create(1L, "NEON");

            assertThat(identifiers.add(ch.getId()))
                    .isTrue();

            service.consume(ch.getId(), 1L);
        }
    }


    @Test
    void generatedChallengesHaveCorrectAnswers() {

        ChallengeService service = new ChallengeService();

        for (int i = 0; i < 1000; i++) {

            Challenge ch = service.create(1L, "NEON");

            String op = ch.getOperation();

            int expected;

            if (op.contains(",")) {

                // Suite géométrique
                String[] terms = op.split(",");

                int first = Integer.parseInt(terms[0].trim());
                int second = Integer.parseInt(terms[1].trim());
                int third = Integer.parseInt(terms[2].trim());
                int fourth = Integer.parseInt(terms[3].trim());

                int ratio = second / first;

                assertThat(ratio).isBetween(2, 3);
                assertThat(second).isEqualTo(first * ratio);
                assertThat(third).isEqualTo(second * ratio);
                assertThat(fourth).isEqualTo(third * ratio);

                expected = fourth * ratio;

            } else if (op.startsWith("?")) {

                // Nombre manquant
                String[] p = op.split(" ");

                expected = Integer.parseInt(p[4])
                        - Integer.parseInt(p[2]);

            } else if (op.startsWith("(")) {

                // Parenthèses
                String[] p = op
                        .replace("(", "")
                        .replace(")", "")
                        .split(" ");

                expected = (
                        Integer.parseInt(p[0])
                                + Integer.parseInt(p[2])
                ) * Integer.parseInt(p[4]);

            } else {

                String[] p = op.split(" ");

                int a = Integer.parseInt(p[0]);
                int b = Integer.parseInt(p[2]);

                if (p.length == 5) {

                    // Priorité opératoire
                    expected = a + b * Integer.parseInt(p[4]);

                } else {

                    // Opérations simples
                    expected = switch (p[1]) {

                        case "+" -> a + b;

                        case "-" -> a - b;

                        case "x" -> a * b;

                        case "/" -> {

                            assertThat(b).isNotZero();
                            assertThat(a % b).isZero();

                            yield a / b;
                        }

                        default -> throw new IllegalArgumentException(
                                "Opération inconnue : " + op
                        );
                    };
                }
            }

            assertThat(ch.getExpectedAnswer())
                    .as("Vérification du défi : %s", op)
                    .isEqualTo(expected);

            service.consume(ch.getId(), 1L);
        }
    }



}
