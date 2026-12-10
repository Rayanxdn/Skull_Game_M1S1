package fr.miage.skull.game.controller;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class FeaturesControllerTest {

    private static String token(String secret) {
        Date now = new Date();
        return Jwts.builder()
                .subject("alice@test.local")
                .claim("id", 7)
                .claim("pseudo", "Alice")
                .claim("roles", List.of("USER"))
                .issuedAt(now)
                .expiration(new Date(now.getTime() + 60_000))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    @SpringBootTest
    @AutoConfigureMockMvc
    @Nested
    class ParDefaut {
        @Autowired MockMvc mockMvc;
        @Value("${jwt.secret}") String secret;

        @Test
        void optionsEteintesParDefaut() throws Exception {
            mockMvc.perform(get("/api/v1/features").header("Authorization", "Bearer " + token(secret)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.shadowAi").value(false))
                    .andExpect(jsonPath("$.tournament").value(false));
        }

        @Test
        void sansJeton_401() throws Exception {
            mockMvc.perform(get("/api/v1/features")).andExpect(status().isUnauthorized());
        }
    }

    @SpringBootTest
    @AutoConfigureMockMvc
    @TestPropertySource(properties = {
            "skull.options.shadow-ai.enabled=true",
            "skull.options.tournament.enabled=true"})
    @Nested
    class Activees {
        @Autowired MockMvc mockMvc;
        @Value("${jwt.secret}") String secret;

        @Test
        void interrupteursActives_sontLusDepuisLaConfiguration() throws Exception {
            mockMvc.perform(get("/api/v1/features").header("Authorization", "Bearer " + token(secret)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.shadowAi").value(true))
                    .andExpect(jsonPath("$.tournament").value(true));
        }
    }
}
