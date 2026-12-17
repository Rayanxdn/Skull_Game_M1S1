package fr.miage.skull.frontend.controller;

import fr.miage.skull.frontend.client.LadderApiClient;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static fr.miage.skull.frontend.controller.GameFixtures.ALICE;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pages du Lot 3 retouchées : historique détaillé (sujet §5.3) et administration des signalements. */
@SpringBootTest
@AutoConfigureMockMvc
class FinitionsPagesRenderingTest {

    @Autowired MockMvc mvc;
    @MockitoBean LadderApiClient ladder;
    @MockitoBean PlayerApiClient players;

    private MockHttpSession session;

    @BeforeEach
    void setUp() {
        session = new MockHttpSession();
        session.setAttribute(SessionKeys.TOKEN, "tok");
        session.setAttribute(SessionKeys.PLAYER_ID, ALICE);
        session.setAttribute(SessionKeys.PSEUDO, "Alice");
        session.setAttribute(SessionKeys.ROLES, List.of("USER"));
    }

    static Map<String, Object> participant(Long id, String name, boolean ai, boolean winner, int points, int discs) {
        Map<String, Object> p = new HashMap<>();
        p.put("playerId", id);
        p.put("displayName", name);
        p.put("ai", ai);
        p.put("winner", winner);
        p.put("forfeited", false);
        p.put("points", points);
        p.put("discsLeft", discs);
        return p;
    }

    static Map<String, Object> finishedGame() {
        Map<String, Object> g = new HashMap<>();
        g.put("gameId", "7");
        g.put("finishedAt", "2026-12-17T20:10:00Z");
        g.put("rounds", 5);
        g.put("won", true);
        g.put("forfeited", false);
        g.put("participants", List.of(
                participant(ALICE, "Alice", false, true, 2, 3),
                participant(20L, "Bob", false, false, 1, 2),
                participant(null, "IA 1", true, false, 0, 1)));
        return g;
    }

    @Test
    void historique_scoreEtDisquesRestantsDeChaqueJoueur() throws Exception {
        when(ladder.getPlayerHistory(ALICE, "tok")).thenReturn(List.of(finishedGame()));

        String html = mvc.perform(get("/players/" + ALICE + "/history").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("17/12/2026 21:10")))
                .andExpect(content().string(containsString("Défis 2/2")))
                .andExpect(content().string(containsString("3 disque(s) restant(s)")))
                .andExpect(content().string(containsString("Défis 1/2")))
                .andExpect(content().string(containsString("2 disque(s) restant(s)")))
                .andExpect(content().string(containsString("Défis 0/2")))
                .andExpect(content().string(containsString("1 disque(s) restant(s)")))
                .andExpect(content().string(containsString("Vainqueur")))
                .andReturn().getResponse().getContentAsString();
        // un seul formulaire de signalement : Bob (ni moi, ni l'IA)
        org.junit.jupiter.api.Assertions.assertEquals(1, html.split("name=\"reportedPlayerId\"", -1).length - 1);
    }

    @Test
    void historique_abandonAffiche() throws Exception {
        Map<String, Object> g = finishedGame();
        g.put("won", false);
        g.put("forfeited", true);
        when(ladder.getPlayerHistory(ALICE, "tok")).thenReturn(List.of(g));

        mvc.perform(get("/players/" + ALICE + "/history").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Abandon")));
    }

    @Test
    void historique_nomsEchappes() throws Exception {
        Map<String, Object> g = finishedGame();
        g.put("participants", List.of(participant(20L, "<script>alert(1)</script>", false, false, 0, 0)));
        when(ladder.getPlayerHistory(ALICE, "tok")).thenReturn(List.of(g));

        mvc.perform(get("/players/" + ALICE + "/history").session(session))
                .andExpect(content().string(not(containsString("<script>alert(1)</script>"))))
                .andExpect(content().string(containsString("&lt;script&gt;")));
    }
}
