package fr.miage.skull.frontend.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class TutorialControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void tutorielPublic() throws Exception {
        mvc.perform(get("/tutorial"))
                .andExpect(status().isOk())
                .andExpect(view().name("tutorial"))
                .andExpect(content().string(
                        containsString("tutorial-spotlight")))
                .andExpect(content().string(
                        containsString("tutorial-card")))
                .andExpect(content().string(
                        containsString("tutorial.js")));
    }

    @Test
    void utiliseLesDisquesOriginaux() throws Exception {
        mvc.perform(get("/tutorial"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("/images/themes/classic/flower.svg")))
                .andExpect(content().string(
                        containsString("/images/themes/classic/skull.svg")))
                .andExpect(content().string(
                        containsString("/images/disc-back.svg")));
    }

    @Test
    void aucunFormulaireDeJeu() throws Exception {
        mvc.perform(get("/tutorial"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        not(containsString("action=\"/games"))))
                .andExpect(content().string(
                        not(containsString("name=\"targetPlayerId\""))));
    }

    @Test
    void accueilContientTutorielEtDisquesOriginaux() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        containsString("href=\"/tutorial\"")))
                .andExpect(content().string(
                        containsString("/images/themes/classic/flower.svg")))
                .andExpect(content().string(
                        containsString("/images/themes/classic/skull.svg")));
    }

    @Test
    void ressourcesTutorielDisponibles() throws Exception {
        mvc.perform(get("/js/tutorial.js"))
                .andExpect(status().isOk());

        mvc.perform(get("/css/tutorial.css"))
                .andExpect(status().isOk());

        mvc.perform(get("/images/disc-back.svg"))
                .andExpect(status().isOk());
    }
}
