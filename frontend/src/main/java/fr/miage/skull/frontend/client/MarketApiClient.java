package fr.miage.skull.frontend.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.ResourceAccessException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@Service
public class MarketApiClient {

    private static final ParameterizedTypeReference<
            List<Map<String, Object>>> LIST_TYPE =
            new ParameterizedTypeReference<>() {};

    private static final ParameterizedTypeReference<
            List<String>> STRINGS_TYPE =
            new ParameterizedTypeReference<>() {};

    private static final ParameterizedTypeReference<
            Map<String, Object>> MAP_TYPE =
            new ParameterizedTypeReference<>() {};

    private final RestClient client;

    public MarketApiClient(
            @Value("${api.market-url}") String marketUrl) {

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();

        JdkClientHttpRequestFactory factory =
                new JdkClientHttpRequestFactory(httpClient);

        factory.setReadTimeout(Duration.ofSeconds(2));

        this.client = RestClient.builder()
                .baseUrl(marketUrl)
                .requestFactory(factory)
                .build();
    }

    public List<Map<String, Object>> listThemes(String token) {
        return call(() -> client.get()
                .uri("/api/v1/market/themes")
                .headers(h -> h.setBearerAuth(token))
                .retrieve()
                .body(LIST_TYPE));
    }

    public List<String> availableThemes(String token) {
        return call(() -> client.get()
                .uri("/api/v1/market/themes/available")
                .headers(h -> h.setBearerAuth(token))
                .retrieve()
                .body(STRINGS_TYPE));
    }

    public Map<String, Object> startPurchase(
            String code, String token) {

        return call(() -> client.post()
                .uri("/api/v1/market/themes/{code}/purchase", code)
                .headers(h -> h.setBearerAuth(token))
                .retrieve()
                .body(MAP_TYPE));
    }

    public void answer(
            String challengeId, int answer, String token) {

        call(() -> client.post()
                .uri("/api/v1/market/purchases/{id}/answer",
                        challengeId)
                .headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("answer", answer))
                .retrieve()
                .toBodilessEntity());
    }

    private <T> T call(Supplier<T> request) {
        try {
            return request.get();

        } catch (RestClientResponseException e) {
            throw new ApiException(
                    e.getStatusCode().value(),
                    "Erreur du marketplace",
                    Map.of());

        } catch (ResourceAccessException e) {
            throw new ApiException(
                    503,
                    "Marketplace indisponible",
                    Map.of());
        }
    }
}