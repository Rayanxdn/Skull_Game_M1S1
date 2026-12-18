package fr.miage.skull.frontend.controller;

import fr.miage.skull.frontend.web.SessionKeys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class HomeControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void accueilPublicSansConnexion() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andExpect(model().attribute("loggedIn", false))
                .andExpect(content().string(
                        containsString("Jouer maintenant")))
                .andExpect(content().string(
                        containsString("Créer un compte")))
                .andExpect(content().string(
                        not(containsString("Accéder au salon"))));
    }

    @Test
    void accueilJoueurConnecte() throws Exception {
        mvc.perform(get("/")
                        .sessionAttr(SessionKeys.TOKEN, "test-token")
                        .sessionAttr(SessionKeys.PLAYER_ID, 1L)
                        .sessionAttr(SessionKeys.PSEUDO, "JoueurTest")
                        .sessionAttr(SessionKeys.ROLES, List.of("PLAYER")))
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andExpect(model().attribute("loggedIn", true))
                .andExpect(content().string(
                        containsString("Accéder au salon")))
                .andExpect(content().string(
                        not(containsString("Jouer maintenant"))));
    }

    @Test
    void salonToujoursProtege() throws Exception {
        mvc.perform(get("/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }
}
