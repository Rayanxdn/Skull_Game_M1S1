package fr.miage.skull.game.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * Appelle {@code GET /api/v1/players/{id}} du player-service avec le jeton du joueur.
 * Le player-service recharge le joueur à chaque requête : un compte banni y reçoit un 403.
 */
@Component
public class PlayerServiceAccountChecker implements AccountStatusChecker {

    private final boolean enabled;
    private final RestClient client;

    public PlayerServiceAccountChecker(
            @Value("${player.api-url:http://localhost:8081}") String baseUrl,
            @Value("${skull.account-check.enabled:true}") boolean enabled) {
        this.enabled = enabled;
        HttpClient http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(2));
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    @Override
    public Status check(String token, Long playerId) {
        if (!enabled) {
            return Status.ACTIVE;
        }
        try {
            client.get()
                    .uri("/api/v1/players/{id}", playerId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .toBodilessEntity();
            return Status.ACTIVE;
        } catch (RestClientResponseException e) {
            int code = e.getStatusCode().value();
            boolean refused = code == 401 || code == 403 || code == 404;
            return refused ? Status.REJECTED : Status.UNAVAILABLE;
        } catch (RestClientException e) {
            return Status.UNAVAILABLE;
        }
    }
}
