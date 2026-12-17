package fr.miage.skull.game.client;

import fr.miage.skull.game.engine.GameState;
import fr.miage.skull.game.engine.PlayerState;
import fr.miage.skull.game.entity.Game;
import fr.miage.skull.game.entity.GameParticipant;
import fr.miage.skull.game.security.ServiceTokenFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
public class LadderClient {

    private final RestClient restClient;
    private final ServiceTokenFactory serviceTokenFactory;

    public LadderClient(
            @Value("${ladder.api-url:http://localhost:8083}") String ladderApiUrl,
            ServiceTokenFactory serviceTokenFactory
    ) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(10));

        String baseUrl = ladderApiUrl.endsWith("/")
                ? ladderApiUrl.substring(0, ladderApiUrl.length() - 1)
                : ladderApiUrl;

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
        this.serviceTokenFactory = serviceTokenFactory;
    }

    /**
     * Envoie le résultat de fin de partie au ladder-service (timeout 2s).
     * Ne lève jamais d'exception vers l'appelant pour ne pas bloquer la partie.
     */
    public boolean sendResult(Game game, GameState state) {
        try {
            LadderResultPayload payload = toPayload(game, state);
            String serviceToken = serviceTokenFactory.create();

            restClient.post()
                    .uri("/api/v1/ladder/results")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + serviceToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();

            return true;
        } catch (Exception ex) {
            log.warn("Échec de l'envoi du résultat de la partie {} vers ladder-service : {}",
                    game.getId(), ex.getMessage());
            return false;
        }
    }

    private LadderResultPayload toPayload(Game game, GameState state) {
        Map<String, PlayerState> stateBySeatId = state != null
                ? state.players().stream().collect(Collectors.toMap(PlayerState::playerId, ps -> ps, (a, b) -> a))
                : Map.of();

        String engineWinnerId = state != null ? state.winnerId() : null;

        List<LadderResultPayload.ParticipantPayload> participants = game.getParticipants().stream()
                .sorted(Comparator.comparingInt(GameParticipant::getSeatOrder))
                .map(p -> {
                    PlayerState ps = stateBySeatId.get(String.valueOf(p.getId()));
                    boolean isWinner = !p.isAi()
                            && !p.isForfeited()
                            && engineWinnerId != null
                            && engineWinnerId.equals(String.valueOf(p.getId()));

                    int points = ps != null ? ps.points() : 0;
                    int discsLeft = ps != null ? ps.discCount() : 0;

                    // Un joueur parti est remplace par une IA mais reste un humain pour le ladder (defaite par abandon)
                    boolean aiForLadder = p.isAi() && !p.isForfeited();
                    String ladderName = p.isForfeited() && p.getDisplayName() != null
                            ? p.getDisplayName().replace(" (IA)", "") : p.getDisplayName();
                    return new LadderResultPayload.ParticipantPayload(
                            p.getSeatOrder(),
                            aiForLadder ? null : p.getPlayerId(),
                            ladderName,
                            aiForLadder,
                            p.isForfeited(),
                            isWinner,
                            points,
                            discsLeft
                    );
                })
                .toList();

        Instant finishedAt = game.getFinishedAt() != null ? game.getFinishedAt() : Instant.now();
        int rounds = state != null ? state.roundNumber() : 0;

        return new LadderResultPayload(game.getId(), finishedAt, rounds, participants);
    }
}
