package fr.miage.skull.frontend.controller;

import fr.miage.skull.frontend.client.PlayerApiClient;
import fr.miage.skull.frontend.web.SessionKeys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static fr.miage.skull.frontend.controller.GameFixtures.ALICE;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Option « Mon compte » allumée : la page, le lien et l'avatar de la barre du haut. */
@SpringBootTest(properties = "skull.options.mon-compte.enabled=true")
@AutoConfigureMockMvc
class AccountPageRenderingTest {

    @Autowired MockMvc mvc;
    @MockitoBean PlayerApiClient players;

    private MockHttpSession session;

    @BeforeEach
    void setUp() {
        session = new MockHttpSession();
        session.setAttribute(SessionKeys.TOKEN, "jeton-secret");
        session.setAttribute(SessionKeys.PLAYER_ID, ALICE);
        session.setAttribute(SessionKeys.PSEUDO, "Alice");
        session.setAttribute(SessionKeys.ROLES, List.of("USER"));
        when(players.getPlayer(ALICE, "jeton-secret")).thenReturn(Map.of("email", "alice@test.fr"));
    }

    private String page() throws Exception {
        return mvc.perform(get("/account").session(session))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private static int count(String html, String text) {
        return html.split(java.util.regex.Pattern.quote(text), -1).length - 1;
    }

    @Test
    void sixEmblemesSixCouleurs_etChoixActuelCoche() throws Exception {
        session.setAttribute(SessionKeys.AVATAR, "fox-sky");
        String html = page();

        assertEquals(6, count(html, "name=\"emblem\""));
        assertEquals(6, count(html, "name=\"tone\""));
        assertEquals(2, count(html, "checked=\"checked\""));
        // 6 emblèmes du formulaire + 1 dans la barre du haut
        assertEquals(7, count(html, "viewBox=\"4 4 20 20\""));
    }

    @Test
    void lienEtEmail_maisJamaisLeJeton() throws Exception {
        mvc.perform(get("/account").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/account\"")))
                .andExpect(content().string(containsString("alice@test.fr")))
                .andExpect(content().string(not(containsString("jeton-secret"))));
    }

    @Test
    void pseudoEchappe() throws Exception {
        session.setAttribute(SessionKeys.PSEUDO, "\"><script>alert(1)</script>");
        mvc.perform(get("/account").session(session))
                .andExpect(content().string(not(containsString("<script>alert(1)</script>"))));
    }

    @Test
    void avatarInconnuEnSession_retourALInitiale() throws Exception {
        session.setAttribute(SessionKeys.AVATAR, "dragon-brass");
        assertEquals(6, count(page(), "viewBox=\"4 4 20 20\""));
    }

    @Test
    void sansConnexion_retourALaConnexion() throws Exception {
        mvc.perform(get("/account")).andExpect(redirectedUrl("/login"));
    }
}
