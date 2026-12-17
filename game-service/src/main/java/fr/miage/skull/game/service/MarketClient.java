package fr.miage.skull.game.service;

import fr.miage.skull.game.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class MarketClient {

    private static final Logger log =
            LoggerFactory.getLogger(MarketClient.class);

    private final RestClient restClient;
    private final JwtService jwtService;

    public MarketClient(
            @Value("${market.api-url:http://localhost:8084}")
            String marketApiUrl,
            JwtService jwtService
    ) {
        this.jwtService = jwtService;

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();

        JdkClientHttpRequestFactory factory =
                new JdkClientHttpRequestFactory(httpClient);

        factory.setReadTimeout(Duration.ofSeconds(2));

        this.restClient = RestClient.builder()
                .baseUrl(marketApiUrl)
                .requestFactory(factory)
                .build();
    }

    public List<String> getAvailableThemes() {

        Set<String> themes =
                new LinkedHashSet<>(Themes.BASE);

        try {
            String[] marketThemes = restClient.get()
                    .uri("/api/v1/market/themes/available")
                    .headers(headers -> headers.setBearerAuth(
                            jwtService.generateServiceToken()
                    ))
                    .retrieve()
                    .body(String[].class);

            if (marketThemes != null) {
                themes.addAll(Arrays.asList(marketThemes));
            }

        } catch (Exception e) {
            log.warn(
                    "MARKET indisponible : utilisation des thèmes de base. {}",
                    e.getMessage()
            );
        }

        return List.copyOf(themes);
    }
}