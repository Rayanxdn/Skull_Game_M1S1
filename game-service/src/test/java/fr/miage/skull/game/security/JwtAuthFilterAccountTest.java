package fr.miage.skull.game.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Le filtre refuse un joueur banni même si son jeton est encore valide. */
class JwtAuthFilterAccountTest {

    private static final String SECRET = "test-secret-test-secret-test-secret-123456";

    private final JwtService jwtService = new JwtService(SECRET);
    private final AtomicInteger chainCalls = new AtomicInteger();
    private final AtomicInteger checks = new AtomicInteger();
    private final AtomicReference<String> checkedToken = new AtomicReference<>();
    private final AtomicReference<Long> checkedId = new AtomicReference<>();

    @AfterEach
    void clean() {
        SecurityContextHolder.clearContext();
    }

    private String validToken() {
        Date now = new Date();
        return Jwts.builder()
                .subject("alice@test.local")
                .claim("id", 7)
                .claim("pseudo", "Alice")
                .claim("roles", List.of("USER"))
                .issuedAt(now)
                .expiration(new Date(now.getTime() + 60_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    private MockHttpServletResponse run(AccountStatusChecker.Status answer, String authorization) throws Exception {
        AccountStatusChecker checker = (token, id) -> {
            checks.incrementAndGet();
            checkedToken.set(token);
            checkedId.set(id);
            return answer;
        };
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (authorization != null) {
            request.addHeader("Authorization", authorization);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> chainCalls.incrementAndGet();
        new JwtAuthFilter(jwtService, checker).doFilter(request, response, chain);
        return response;
    }

    @Test
    void compteActif_laRequetePasseEtLeJoueurEstIdentifie() throws Exception {
        String token = validToken();

        MockHttpServletResponse response = run(AccountStatusChecker.Status.ACTIVE, "Bearer " + token);

        assertEquals(200, response.getStatus());
        assertEquals(1, chainCalls.get());
        AuthPlayer player = (AuthPlayer) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        assertEquals(7L, player.id());
        assertEquals("Alice", player.pseudo());
        assertEquals(token, checkedToken.get());
        assertEquals(7L, checkedId.get());
    }

    @Test
    void compteBanni_jetonValide_refuseAvec403() throws Exception {
        MockHttpServletResponse response = run(AccountStatusChecker.Status.REJECTED, "Bearer " + validToken());

        assertEquals(403, response.getStatus());
        assertEquals(0, chainCalls.get());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void playerServiceInjoignable_refuseAvec503() throws Exception {
        MockHttpServletResponse response = run(AccountStatusChecker.Status.UNAVAILABLE, "Bearer " + validToken());

        assertEquals(503, response.getStatus());
        assertEquals(0, chainCalls.get());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void jetonFalsifie_lePlayerServiceNEstPasInterroge() throws Exception {
        MockHttpServletResponse response = run(AccountStatusChecker.Status.ACTIVE, "Bearer n-importe-quoi");

        assertEquals(200, response.getStatus());
        assertEquals(0, checks.get());
        assertEquals(1, chainCalls.get());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void sansJeton_lePlayerServiceNEstPasInterroge() throws Exception {
        run(AccountStatusChecker.Status.ACTIVE, null);

        assertEquals(0, checks.get());
        assertEquals(1, chainCalls.get());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
