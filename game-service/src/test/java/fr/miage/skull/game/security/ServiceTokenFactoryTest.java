package fr.miage.skull.game.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ServiceTokenFactoryTest {

    private static final String SECRET = "test-secret-test-secret-test-secret-123456";

    @Test
    void jetonValide_sujetEtRoleService() {
        String token = new ServiceTokenFactory(SECRET, 60).create();

        Claims claims = new JwtService(SECRET).parse(token);

        assertEquals("game-service", claims.getSubject());
        assertEquals(List.of("SERVICE"), claims.get("roles", List.class));
        assertNull(claims.get("id"), "pas d'identifiant de joueur dans un jeton de service");
    }

    @Test
    void jetonExpire_refuse() {
        String token = new ServiceTokenFactory(SECRET, -1).create();

        assertThrows(ExpiredJwtException.class, () -> new JwtService(SECRET).parse(token));
    }

    @Test
    void autreSecret_refuse() {
        String token = new ServiceTokenFactory(SECRET, 60).create();

        assertThrows(JwtException.class,
                () -> new JwtService("un-autre-secret-un-autre-secret-123456789").parse(token));
    }

    @Test
    void deuxAppels_donnentDesJetonsValides() {
        ServiceTokenFactory factory = new ServiceTokenFactory(SECRET, 60);
        JwtService jwt = new JwtService(SECRET);

        assertDoesNotThrow(() -> jwt.parse(factory.create()));
        assertDoesNotThrow(() -> jwt.parse(factory.create()));
    }
}
