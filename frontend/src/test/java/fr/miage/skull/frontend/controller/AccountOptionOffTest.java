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

import java.util.List;

import static fr.miage.skull.frontend.controller.GameFixtures.ALICE;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Vérifie le comportement lorsque Mon compte est explicitement désactivé. */
@SpringBootTest(properties = "skull.options.mon-compte.enabled=false")
@AutoConfigureMockMvc
class AccountOptionOffTest {

    @Autowired MockMvc mvc;
    @MockitoBean PlayerApiClient players;
    @MockitoBean LadderApiClient ladder;

    private MockHttpSession session;

    @BeforeEach
    void setUp() {
        session = new MockHttpSession();
        session.setAttribute(SessionKeys.TOKEN, "tok");
        session.setAttribute(SessionKeys.PLAYER_ID, ALICE);
        session.setAttribute(SessionKeys.PSEUDO, "Alice");
        session.setAttribute(SessionKeys.ROLES, List.of("USER"));
        session.setAttribute(SessionKeys.AVATAR, "fox-sky");
    }

    @Test
    void pageEtActions_repondent404() throws Exception {
        mvc.perform(get("/account").session(session)).andExpect(status().isNotFound());
        mvc.perform(post("/account/pseudo").session(session).param("pseudo", "Zoé"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/account/avatar").session(session).param("emblem", "owl").param("tone", "sky"))
                .andExpect(status().isNotFound());
        verifyNoInteractions(players);
    }

    @Test
    void barreDuHaut_sansLienNiAvatar() throws Exception {
        mvc.perform(get("/ranking").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Mon compte"))))
                .andExpect(content().string(not(containsString("tone-sky"))));
    }
}
