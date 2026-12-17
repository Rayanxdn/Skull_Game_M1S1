package fr.miage.skull.game.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

/**
 * Fabrique le jeton que le game-service présente aux autres services (ladder, market)
 * quand il agit en son nom, et non au nom d'un joueur.
 * Même clé que les jetons des joueurs ; seul le rôle SERVICE les distingue.
 */
@Component
public class ServiceTokenFactory {

    public static final String ROLE_SERVICE = "SERVICE";
    private static final String SUBJECT = "game-service";

    private final SecretKey key;
    private final long ttlSeconds;

    public ServiceTokenFactory(@Value("${jwt.secret}") String secret,
                               @Value("${skull.service-token.ttl-seconds:60}") long ttlSeconds) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.ttlSeconds = ttlSeconds;
    }

    /** Un nouveau jeton, valable quelques secondes : à créer à chaque appel. */
    public String create() {
        Date now = new Date();
        return Jwts.builder()
                .subject(SUBJECT)
                .claim("roles", List.of(ROLE_SERVICE))
                .issuedAt(now)
                .expiration(new Date(now.getTime() + ttlSeconds * 1000))
                .signWith(key)
                .compact();
    }
}
