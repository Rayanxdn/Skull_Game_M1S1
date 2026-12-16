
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
}
