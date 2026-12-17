package fr.miage.skull.frontend.controller;

import fr.miage.skull.frontend.client.ApiException;
import fr.miage.skull.frontend.client.PlayerApiClient;
import fr.miage.skull.frontend.web.SessionKeys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

class AccountControllerTest {

    private PlayerApiClient api;
    private MockMvc mvc;
    private MockHttpSession session;

    @BeforeEach
    void setUp() {
        api = Mockito.mock(PlayerApiClient.class);
        mvc = MockMvcBuilders.standaloneSetup(new AccountController(api))
                .setViewResolvers(new InternalResourceViewResolver("/WEB-INF/", ".html"))
                .build();
        session = new MockHttpSession();
        session.setAttribute(SessionKeys.TOKEN, "tok");
        session.setAttribute(SessionKeys.PLAYER_ID, 10L);
        session.setAttribute(SessionKeys.PSEUDO, "Alice");
    }

    @Test
    void pseudo_enregistrePuisMisAJourEnSession() throws Exception {
        when(api.updateProfile(10L, "Zoé", null, "tok")).thenReturn(Map.of("id", 10, "pseudo", "Zoé"));

        mvc.perform(post("/account/pseudo").session(session).param("pseudo", "  Zoé "))
                .andExpect(redirectedUrl("/account"))
                .andExpect(flash().attributeExists("success"));

        assertEquals("Zoé", session.getAttribute(SessionKeys.PSEUDO));
    }

    @Test
    void idEnvoyeParLeNavigateur_estIgnore() throws Exception {
        when(api.updateProfile(10L, "Zoé", null, "tok")).thenReturn(Map.of("pseudo", "Zoé"));

        mvc.perform(post("/account/pseudo").session(session)
                        .param("pseudo", "Zoé").param("id", "99").param("playerId", "99"))
                .andExpect(redirectedUrl("/account"));

        verify(api).updateProfile(10L, "Zoé", null, "tok");
        verifyNoMoreInteractions(api);
    }

    @Test
    void pseudoRefuse_afficheLeMessageDuService() throws Exception {
        when(api.updateProfile(10L, "", null, "tok"))
                .thenThrow(new ApiException(400, "invalide", Map.of("pseudo", "Le pseudo est trop court")));

        mvc.perform(post("/account/pseudo").session(session).param("pseudo", " "))
                .andExpect(redirectedUrl("/account"))
                .andExpect(flash().attribute("error", "Le pseudo est trop court"));

        assertEquals("Alice", session.getAttribute(SessionKeys.PSEUDO));
    }

    @Test
    void avatar_enregistrePuisMisAJourEnSession() throws Exception {
        when(api.updateProfile(10L, null, "fox-sky", "tok")).thenReturn(Map.of("avatar", "fox-sky"));

        mvc.perform(post("/account/avatar").session(session).param("emblem", "fox").param("tone", "sky"))
                .andExpect(redirectedUrl("/account"))
                .andExpect(flash().attribute("success", "Avatar enregistré."));

        assertEquals("fox-sky", session.getAttribute(SessionKeys.AVATAR));
    }

    @Test
    void jetonExpireOuCompteBanni_fermeLaSession() throws Exception {
        for (int status : new int[]{401, 403}) {
            MockHttpSession s = new MockHttpSession();
            s.setAttribute(SessionKeys.TOKEN, "tok");
            s.setAttribute(SessionKeys.PLAYER_ID, 10L);
            Mockito.reset(api);
            when(api.getPlayer(10L, "tok")).thenThrow(new ApiException(status, null, Map.of()));

            mvc.perform(get("/account").session(s)).andExpect(redirectedUrl("/login?expired"));
            assertTrue(s.isInvalid());
        }
    }
}
