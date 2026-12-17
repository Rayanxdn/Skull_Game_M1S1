package fr.miage.skull.player;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest {

    private static final String PASSWORD = "secret123";

    @Autowired MockMvc mockMvc;
   ObjectMapper objectMapper = new ObjectMapper();

    // ---------- helpers ----------

    private String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@test.local";
    }

    private long register(String pseudo, String email) throws Exception {
        String body = objectMapper.writeValueAsString(
                Map.of("pseudo", pseudo, "email", email, "password", PASSWORD));
        String response = mockMvc.perform(post("/api/v1/players/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private ResultActions loginRequest(String email, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
        return mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String loginToken(String email, String password) throws Exception {
        String response = loginRequest(email, password)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("token").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    // ---------- accès public / sans token ----------

    @Test
    void ping_isPublic() throws Exception {
        mockMvc.perform(get("/ping")).andExpect(status().isOk());
    }

    @Test
    void protectedEndpoint_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/players/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpoint_withInvalidToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/players/1").header("Authorization", "Bearer n-importe-quoi"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- connexion ----------

    @Test
    void login_withValidCredentials_returnsToken() throws Exception {
        String email = uniqueEmail();
        register("Bob", email);
        loginRequest(email, PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.roles[0]").value("USER"));
    }

    @Test
    void login_withWrongPassword_returns401() throws Exception {
        String email = uniqueEmail();
        register("Bob", email);
        loginRequest(email, "mauvais-mot-de-passe").andExpect(status().isUnauthorized());
    }

    // ---------- rôles ----------

    @Test
    void user_cannotListAllPlayers_returns403() throws Exception {
        String email = uniqueEmail();
        register("Bob", email);
        String token = loginToken(email, PASSWORD);

        mockMvc.perform(get("/api/v1/players").header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_canListAllPlayers() throws Exception {
        String adminToken = loginToken("admin@test.local", "AdminTest123!");

        mockMvc.perform(get("/api/v1/players").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());
    }

    @Test
    void user_cannotBanAnotherPlayer_returns403() throws Exception {
        long victimId = register("Victime", uniqueEmail());
        String attackerEmail = uniqueEmail();
        register("Attaquant", attackerEmail);
        String attackerToken = loginToken(attackerEmail, PASSWORD);

        mockMvc.perform(put("/api/v1/players/" + victimId + "/ban")
                        .param("banned", "true")
                        .header("Authorization", bearer(attackerToken)))
                .andExpect(status().isForbidden());
    }

    // ---------- propriété du compte ----------

    @Test
    void user_canModifyOwnAccount() throws Exception {
        String email = uniqueEmail();
        long id = register("Bob", email);
        String token = loginToken(email, PASSWORD);

        mockMvc.perform(put("/api/v1/players/" + id)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pseudo\":\"Robert\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pseudo").value("Robert"));
    }

    @Test
    void user_cannotModifyAnotherAccount_returns403() throws Exception {
        long victimId = register("Victime", uniqueEmail());
        String attackerEmail = uniqueEmail();
        register("Attaquant", attackerEmail);
        String attackerToken = loginToken(attackerEmail, PASSWORD);

        mockMvc.perform(put("/api/v1/players/" + victimId)
                        .header("Authorization", bearer(attackerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pseudo\":\"hack\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void user_cannotDeleteAnotherAccount_returns403() throws Exception {
        long victimId = register("Victime", uniqueEmail());
        String attackerEmail = uniqueEmail();
        register("Attaquant", attackerEmail);
        String attackerToken = loginToken(attackerEmail, PASSWORD);

        mockMvc.perform(delete("/api/v1/players/" + victimId)
                        .header("Authorization", bearer(attackerToken)))
                .andExpect(status().isForbidden());
    }

    @Test
    void user_canDeleteOwnAccount_returns204() throws Exception {
        String email = uniqueEmail();
        long id = register("Bob", email);
        String token = loginToken(email, PASSWORD);

        mockMvc.perform(delete("/api/v1/players/" + id)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isNoContent());
    }

    // ---------- Mon compte : pseudo et avatar ----------

    private ResultActions updateProfile(long id, String token, Map<String, String> body) throws Exception {
        return mockMvc.perform(put("/api/v1/players/" + id)
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    @Test
    void avatar_fromTheClosedList_isSavedAndReturnedAtLogin() throws Exception {
        String email = uniqueEmail();
        long id = register("Bob", email);
        String token = loginToken(email, PASSWORD);

        updateProfile(id, token, Map.of("avatar", "owl-brass"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avatar").value("owl-brass"))
                .andExpect(jsonPath("$.pseudo").value("Bob"))
                .andExpect(jsonPath("$.email").value(email));

        // changer le pseudo ne touche pas à l'avatar
        updateProfile(id, token, Map.of("pseudo", "Zoé d'Arc-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pseudo").value("Zoé d'Arc-2"))
                .andExpect(jsonPath("$.avatar").value("owl-brass"));

        loginRequest(email, PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avatar").value("owl-brass"));
    }

    @Test
    void avatar_outsideTheClosedList_returns400() throws Exception {
        String email = uniqueEmail();
        long id = register("Bob", email);
        String token = loginToken(email, PASSWORD);

        for (String avatar : new String[]{"", "owl", "dragon-brass", "owl-pink", "OWL-BRASS", "owl-brass ",
                "https://exemple.fr/a.png", "<script>alert(1)</script>"}) {
            updateProfile(id, token, Map.of("avatar", avatar))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.invalidParams.avatar").value("Avatar inconnu"));
        }
    }

    @Test
    void pseudo_emptyTooLongOrWithHtml_returns400() throws Exception {
        String email = uniqueEmail();
        long id = register("Bob", email);
        String token = loginToken(email, PASSWORD);

        for (String pseudo : new String[]{"", "   ", "a", "a".repeat(25), "Bob ", "<b>Bob</b>"}) {
            updateProfile(id, token, Map.of("pseudo", pseudo))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.invalidParams.pseudo").isNotEmpty());
        }
        updateProfile(id, token, Map.of("pseudo", "a".repeat(24))).andExpect(status().isOk());
    }

    @Test
    void avatar_ofAnotherPlayer_returns403_andWithoutToken401() throws Exception {
        long victimId = register("Victime", uniqueEmail());
        String attackerEmail = uniqueEmail();
        register("Attaquant", attackerEmail);

        updateProfile(victimId, loginToken(attackerEmail, PASSWORD), Map.of("avatar", "fox-sky"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/players/" + victimId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"avatar\":\"fox-sky\"}"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- bannissement ----------

    @Test
    void bannedPlayer_cannotLogin_andOldTokenIsRejected() throws Exception {
        String email = uniqueEmail();
        long id = register("Tricheur", email);
        String oldToken = loginToken(email, PASSWORD);
        String adminToken = loginToken("admin@test.local", "AdminTest123!");

        mockMvc.perform(put("/api/v1/players/" + id + "/ban")
                        .param("banned", "true")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());

        // plus de nouvelle connexion
        loginRequest(email, PASSWORD).andExpect(status().isForbidden());

        // et l'ancien token, pourtant encore valide, est rejeté
        mockMvc.perform(get("/api/v1/players/" + id).header("Authorization", bearer(oldToken)))
                .andExpect(status().isForbidden());
    }


    // ---------- signalements ----------

    @Test
    void report_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/api/v1/players/1/report")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Triche suspectée\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void user_cannotListReports_returns403() throws Exception {
        String email = uniqueEmail();
        register("Joueur", email);
        String token = loginToken(email, PASSWORD);

        mockMvc.perform(get("/api/v1/reports").header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_canListReports_returns200() throws Exception {
        String adminToken = loginToken("admin@test.local", "AdminTest123!");

        mockMvc.perform(get("/api/v1/reports")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());
    }


    @Test
    void user_canReportAnotherPlayer_returns201() throws Exception {
        // Créer le joueur qui sera signalé
        long reportedPlayerId = register(
                "JoueurSignale",
                uniqueEmail()
        );

        // Créer le joueur qui effectue le signalement
        String reporterEmail = uniqueEmail();
        long reporterId = register("JoueurTemoin", reporterEmail);
        String reporterToken = loginToken(reporterEmail, PASSWORD);

        // Envois le signalement avec son JWT
        mockMvc.perform(post("/api/v1/players/" + reportedPlayerId + "/report")
                        .header("Authorization", bearer(reporterToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "reason": "Comportement suspect",
                                  "gameId": 12345
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reporterId").value(reporterId))
                .andExpect(jsonPath("$.reportedPlayerId").value(reportedPlayerId))
                .andExpect(jsonPath("$.reason").value("Comportement suspect"))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }


    @Test
    void report_unknownPlayer_returns404() throws Exception {
        String email = uniqueEmail();
        register("Temoin", email);
        String token = loginToken(email, PASSWORD);

        mockMvc.perform(post("/api/v1/players/999999999/report")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Triche suspectée\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void report_duplicate_returns409() throws Exception {
        long reportedPlayerId = register(
                "JoueurSignale",
                uniqueEmail()
        );

        String reporterEmail = uniqueEmail();
        register("Temoin", reporterEmail);
        String token = loginToken(reporterEmail, PASSWORD);

        String body = """
                {
                  "reason": "Comportement suspect",
                  "gameId": 98765
                }
                """;

        // Premier signalement : accepté
        mockMvc.perform(post("/api/v1/players/" + reportedPlayerId + "/report")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        // Deuxième signalement identique : refusé
        mockMvc.perform(post("/api/v1/players/" + reportedPlayerId + "/report")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());
    }


    @Test
    void dismissReport_userGets403_adminClosesItWithoutBan() throws Exception {
        long reportedPlayerId = register("Accuse", uniqueEmail());
        String reporterEmail = uniqueEmail();
        register("Plaignant", reporterEmail);
        String reporterToken = loginToken(reporterEmail, PASSWORD);

        String response = mockMvc.perform(post("/api/v1/players/" + reportedPlayerId + "/report")
                        .header("Authorization", bearer(reporterToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Signalement infondé\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long reportId = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(put("/api/v1/reports/" + reportId + "/dismiss")
                        .header("Authorization", bearer(reporterToken)))
                .andExpect(status().isForbidden());

        String adminToken = loginToken("admin@test.local", "AdminTest123!");
        mockMvc.perform(put("/api/v1/reports/" + reportId + "/dismiss")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TREATED"));

        mockMvc.perform(put("/api/v1/reports/999999/dismiss")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNotFound());

        // le joueur signalé n'est pas banni : il peut toujours être consulté par l'admin
        mockMvc.perform(get("/api/v1/players/" + reportedPlayerId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.banned").value(false));
    }

    @Test
    void banningPlayer_marksOpenReportsAsTreated() throws Exception {
        // Créer le joueur qui sera signalé
        long reportedPlayerId = register(
                "JoueurSignale",
                uniqueEmail()
        );

        // Créer le joueur qui effectue le signalement
        String reporterEmail = uniqueEmail();
        register("Temoin", reporterEmail);
        String reporterToken = loginToken(reporterEmail, PASSWORD);

        // Créer un signalement
        String response = mockMvc.perform(
                        post("/api/v1/players/" + reportedPlayerId + "/report")
                                .header("Authorization", bearer(reporterToken))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"reason\":\"Triche suspectée\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn().getResponse().getContentAsString();

        long reportId = objectMapper.readTree(response).get("id").asLong();

        // Bannir le joueur avec un compte administrateur
        String adminToken = loginToken("admin@test.local", "AdminTest123!");

        mockMvc.perform(put("/api/v1/players/" + reportedPlayerId + "/ban")
                        .param("banned", "true").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());

        // Vérifier que le signalement est maintenant traité
        mockMvc.perform(get("/api/v1/reports").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + reportId + ")].status").value("TREATED"));
    }

}
