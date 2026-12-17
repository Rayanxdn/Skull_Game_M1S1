
package fr.miage.skull.market;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import fr.miage.skull.market.domain.PurchasedThemeRepository;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;



@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:markettest;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "skull.jwt.secret=market-test-secret-at-least-32-bytes",
        "skull.options.shadowAi.enabled=false",
        "skull.options.tournament.enabled=false"
})
@AutoConfigureMockMvc
class MarketApiTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    PurchasedThemeRepository purchased;

    private final ObjectMapper json = new ObjectMapper();

    private RequestPostProcessor player(Long id) {
        return jwt()
                .jwt(j -> j
                        .subject("joueur" + id + "@example.com")
                        .claim("id", id)
                        .claim("pseudo", "Joueur" + id)
                        .claim("roles", List.of("USER")))
                .authorities(
                        new SimpleGrantedAuthority("ROLE_USER")
                );
    }

    private RequestPostProcessor service() {
        return jwt()
                .jwt(j -> j
                        .subject("game-service")
                        .claim("roles", List.of("SERVICE")))
                .authorities(
                        new SimpleGrantedAuthority("ROLE_SERVICE")
                );
    }


    /**
     * Résout l'opération comme le ferait un joueur.
     * Test en boîte noire.
     * Compatible avec les huit catégories de défis.
     */
    private int solve(String op) {

        // Suite géométrique
        if (op.contains(",")) {

            String[] terms = op.split(",");

            int first = Integer.parseInt(terms[0].trim());
            int second = Integer.parseInt(terms[1].trim());
            int last = Integer.parseInt(terms[3].trim());

            int ratio = second / first;

            return last * ratio;
        }

        // Nombre manquant
        if (op.startsWith("?")) {

            String[] p = op.split(" ");

            int known = Integer.parseInt(p[2]);
            int total = Integer.parseInt(p[4]);

            return total - known;
        }

        // Calcul avec parenthèses
        if (op.startsWith("(")) {

            String[] p = op
                    .replace("(", "")
                    .replace(")", "")
                    .split(" ");

            int a = Integer.parseInt(p[0]);
            int b = Integer.parseInt(p[2]);
            int c = Integer.parseInt(p[4]);

            return (a + b) * c;
        }

        String[] p = op.split(" ");

        // Priorité opératoire
        if (p.length == 5) {

            int a = Integer.parseInt(p[0]);
            int b = Integer.parseInt(p[2]);
            int c = Integer.parseInt(p[4]);

            return a + b * c;
        }

        // Opérations simples
        int a = Integer.parseInt(p[0]);
        int b = Integer.parseInt(p[2]);

        return switch (p[1]) {
            case "+" -> a + b;
            case "-", "−" -> a - b;
            case "*", "×", "x" -> a * b;
            case "/" -> a / b;
            default -> throw new IllegalArgumentException(
                    "Opération inconnue : " + op
            );
        };
    }


    @Test
    void solverSupportsAllEightChallengeTypes() {

        assertThat(solve("42 + 36")).isEqualTo(78);

        assertThat(solve("85 - 32")).isEqualTo(53);

        assertThat(solve("17 x 4")).isEqualTo(68);

        assertThat(solve("108 / 9")).isEqualTo(12);

        assertThat(solve("12 + 5 x 3")).isEqualTo(27);

        assertThat(solve("(12 + 8) x 3")).isEqualTo(60);

        assertThat(solve("? + 24 = 67")).isEqualTo(43);

        assertThat(solve("3, 6, 12, 24, ?")).isEqualTo(48);
    }



    private JsonNode startPurchase(Long playerId, String code)
            throws Exception {

        String body = mvc.perform(
                        post("/api/v1/market/themes/"
                                + code + "/purchase")
                                .with(player(playerId))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.challengeId").exists())
                .andExpect(jsonPath("$.operation").exists())
                .andExpect(jsonPath("$.expiresAt").exists())
                .andExpect(jsonPath("$.answer").doesNotExist())
                .andExpect(jsonPath("$.expectedAnswer").doesNotExist())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return json.readTree(body);
    }

    private ResultActions answer(
            Long playerId,
            String challengeId,
            int value) throws Exception {

        return mvc.perform(
                post("/api/v1/market/purchases/"
                        + challengeId + "/answer")
                        .with(player(playerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":" + value + "}")
        );
    }

    @Test
    void baseThemesAlwaysAvailable() throws Exception {

        mvc.perform(
                        get("/api/v1/market/themes/available")
                                .with(player(1L))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@=='CLASSIC')]").exists())
                .andExpect(jsonPath("$[?(@=='MUERTOS')]").exists())
                .andExpect(jsonPath("$[?(@=='CELTIQUE')]").exists());
    }

    @Test
    void playerCanReadCatalogue() throws Exception {

        mvc.perform(
                        get("/api/v1/market/themes")
                                .with(player(1L))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void serviceTokenCanReadAvailableButNotPurchase()
            throws Exception {

        mvc.perform(
                        get("/api/v1/market/themes/available")
                                .with(service())
                )
                .andExpect(status().isOk());

        mvc.perform(
                        post("/api/v1/market/themes/NEON/purchase")
                                .with(service())
                )
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousIsRejected() throws Exception {

        mvc.perform(get("/api/v1/market/themes"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void featuresArePublicAndOff() throws Exception {

        mvc.perform(get("/api/v1/features"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shadowAi").value(false))
                .andExpect(jsonPath("$.tournament").value(false));
    }

    @Test
    void purchaseOfBaseThemeIsConflict() throws Exception {

        mvc.perform(
                        post("/api/v1/market/themes/CLASSIC/purchase")
                                .with(player(1L))
                )
                .andExpect(status().isConflict());
    }

    @Test
    void unknownThemeIs404() throws Exception {

        mvc.perform(
                        post("/api/v1/market/themes/NOPE/purchase")
                                .with(player(1L))
                )
                .andExpect(status().isNotFound());
    }

    @Test
    void correctAnswerUnlocksThemeForEveryoneAndIsSingleUse()
            throws Exception {

        Long alice = 1L;
        Long bob = 2L;

        JsonNode ch = startPurchase(alice, "SAMOURAI");

        int good = solve(ch.get("operation").asText());

        answer(alice, ch.get("challengeId").asText(), good)
                .andExpect(status().isOk());

        // Débloqué pour un autre joueur
        mvc.perform(
                        get("/api/v1/market/themes/available")
                                .with(player(bob))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@=='SAMOURAI')]").exists());

        // Usage unique
        answer(alice, ch.get("challengeId").asText(), good)
                .andExpect(status().isNotFound());
    }

    @Test
    void wrongAnswerIs422ThenChallengeIsInvalidated()
            throws Exception {

        Long alice = 1L;

        JsonNode ch = startPurchase(alice, "GOTHIQUE");

        int good = solve(ch.get("operation").asText());

        answer(alice, ch.get("challengeId").asText(), good + 1)
                .andExpect(status().isUnprocessableEntity());

        answer(alice, ch.get("challengeId").asText(), good)
                .andExpect(status().isNotFound());

        String avail = mvc.perform(
                        get("/api/v1/market/themes/available")
                                .with(player(alice))
                )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(avail).doesNotContain("GOTHIQUE");
    }

    @Test
    void challengeOfAnotherPlayerIs403AndStaysUsable()
            throws Exception {

        Long alice = 1L;
        Long mallory = 3L;

        JsonNode ch = startPurchase(alice, "NEON");

        int good = solve(ch.get("operation").asText());

        answer(mallory, ch.get("challengeId").asText(), good)
                .andExpect(status().isForbidden());

        answer(alice, ch.get("challengeId").asText(), good)
                .andExpect(status().isOk());
    }

    @Test
    void unknownChallengeIs404() throws Exception {

        answer(1L, UUID.randomUUID().toString(), 1)
                .andExpect(status().isNotFound());
    }

    @Test
    void playerWithoutIdCannotPurchase() throws Exception {

        mvc.perform(
                        post("/api/v1/market/themes/SAMOURAI/purchase")
                                .with(jwt()
                                        .jwt(j -> j
                                                .subject("invalid@example.com")
                                                .claim("roles", List.of("USER")))
                                        .authorities(
                                                new SimpleGrantedAuthority(
                                                        "ROLE_USER"
                                                )
                                        ))
                )
                .andExpect(status().isForbidden());
    }


    @Test
    void secondPurchaseDoesNotOverwriteFirstPurchase()
            throws Exception {

        Long alice = 1L;
        Long bob = 2L;

        // Les deux joueurs obtiennent un défi
        // avant que le thème soit débloqué.
        JsonNode first = startPurchase(alice, "PHARAON");
        JsonNode second = startPurchase(bob, "PHARAON");

        int firstAnswer = solve(first.get("operation").asText());
        int secondAnswer = solve(second.get("operation").asText());

        // Le premier joueur débloque le thème.
        answer(alice, first.get("challengeId").asText(), firstAnswer)
                .andExpect(status().isOk());

        // Le deuxième joueur ne peut pas écraser l'achat.
        answer(bob, second.get("challengeId").asText(), secondAnswer)
                .andExpect(status().isConflict());

        // Le premier acheteur reste enregistré.
        assertThat(purchased.findById("PHARAON")
                .orElseThrow()
                .getPurchasedBy())
                .isEqualTo(alice);

        // Le deuxième défi a également été consommé.
        answer(bob, second.get("challengeId").asText(), secondAnswer)
                .andExpect(status().isNotFound());
    }


    @Test
    void concurrentPurchasesOnlyUnlockThemeOnce()
            throws Exception {

        Long alice = 1L;
        Long bob = 2L;

        JsonNode first = startPurchase(alice, "VIKING");
        JsonNode second = startPurchase(bob, "VIKING");

        String firstId = first.get("challengeId").asText();
        String secondId = second.get("challengeId").asText();

        int firstAnswer = solve(first.get("operation").asText());
        int secondAnswer = solve(second.get("operation").asText());

        ExecutorService executor = Executors.newFixedThreadPool(2);

        CountDownLatch start = new CountDownLatch(1);

        try {

            Future<Integer> firstStatus = executor.submit(() -> {

                start.await();

                return answer(alice, firstId, firstAnswer)
                        .andReturn()
                        .getResponse()
                        .getStatus();
            });

            Future<Integer> secondStatus = executor.submit(() -> {

                start.await();

                return answer(bob, secondId, secondAnswer)
                        .andReturn()
                        .getResponse()
                        .getStatus();
            });

            // Lance les deux réponses simultanément.
            start.countDown();

            int statusAlice = firstStatus.get(10, TimeUnit.SECONDS);
            int statusBob = secondStatus.get(10, TimeUnit.SECONDS);

            // Un seul joueur réussit l'achat.
            assertThat(List.of(statusAlice, statusBob))
                    .containsExactlyInAnyOrder(200, 409);

            Long winner = statusAlice == 200 ? alice : bob;

            // L'acheteur enregistré est celui qui a réussi.
            assertThat(purchased.findById("VIKING")
                    .orElseThrow()
                    .getPurchasedBy())
                    .isEqualTo(winner);

        } finally {

            executor.shutdownNow();
        }
    }


}
