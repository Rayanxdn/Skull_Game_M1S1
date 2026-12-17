package fr.miage.skull.frontend.client;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class LadderApiClient {

    private final RestClient client;

    public LadderApiClient(@Qualifier("ladderRestClient") RestClient ladderRestClient) {
        this.client = ladderRestClient;
    }

    public List getRanking(String sort, int limit, String token) {
        String safeSort = "ratio".equalsIgnoreCase(sort) ? "ratio" : "wins";
        int safeLimit = limit > 0 ? limit : 20;
        try {
            return client.get()
                    .uri("/api/v1/ladder/ranking?sort={sort}&limit={limit}", safeSort, safeLimit)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .body(List.class);
        } catch (RestClientResponseException e) {
            throw toApiException(e);
        } catch (ResourceAccessException e) {
            throw new ApiException(503, "Le service de classement est indisponible", Map.of());
        }
    }

    public List getPlayerHistory(Long playerId, String token) {
        try {
            return client.get()
                    .uri("/api/v1/ladder/players/{id}/history", playerId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .body(List.class);
        } catch (RestClientResponseException e) {
            throw toApiException(e);
        } catch (ResourceAccessException e) {
            throw new ApiException(503, "Le service de classement est indisponible", Map.of());
        }
    }

    private ApiException toApiException(RestClientResponseException e) {
        Map fields = new HashMap();
        String detail = null;
        try {
            Map body = e.getResponseBodyAs(Map.class);
            if (body != null) {
                Object d = body.get("detail");
                if (d != null) {
                    detail = d.toString();
                }
                if (body.get("invalidParams") instanceof Map params) {
                    params.forEach((k, v) -> fields.put(String.valueOf(k), String.valueOf(v)));
                }
            }
        } catch (Exception ignored) {
        }
        return new ApiException(e.getStatusCode().value(), detail, fields);
    }
}
