package fr.miage.skull.game.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Service
public class JwtService {

    private final SecretKey key;

    public JwtService(@Value("${jwt.secret}") String secret) {
        // la même clé que le player-service, construite à partir du même secret
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /** Vérifie la signature et la date d'expiration, puis renvoie le contenu du jeton.
     *  Lance une JwtException si le jeton est invalide, falsifié ou expiré. */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String generateServiceToken() {
        java.time.Instant now = java.time.Instant.now();
        return Jwts.builder()
                .subject("game-service")
                .claim("id", 0L)
                .claim("roles", java.util.List.of("SERVICE"))
                .claim("pseudo", "game-service")
                .issuedAt(java.util.Date.from(now))
                .expiration(java.util.Date.from(now.plusSeconds(60)))
                .signWith(key)
                .compact();
    }
}
