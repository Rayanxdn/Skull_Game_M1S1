package fr.miage.skull.game.ai;

import fr.miage.skull.game.engine.GameState;
import fr.miage.skull.game.engine.SkullGameEngine;
import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Branche le « Joueur de l'ombre » sur GameService. N'existe que si l'option est activée.
 * Les simulations utilisent le moteur brut (pas celui qui observe les vraies parties).
 */
@Service
@ConditionalOnProperty(name = "skull.options.shadow-ai.enabled", havingValue = "true")
public class ShadowAiService {

    private static final Logger log = LoggerFactory.getLogger(ShadowAiService.class);

    private final AiStrategy fallback = new StandardAiStrategy();
    private final ShadowStrategy strategy;
    private final PlayerStyleStore styleStore;
    private final EntityManager entityManager;

    public ShadowAiService(SkullGameEngine engine, PlayerStyleStore styleStore, EntityManager entityManager,
                           @Value("${skull.options.shadow-ai.budget-ms:200}") long budgetMs,
                           @Value("${skull.options.shadow-ai.hypotheses:300}") int hypotheses) {
        this.styleStore = styleStore;
        this.entityManager = entityManager;
        this.strategy = new ShadowStrategy(engine, this::styleOfSeat, budgetMs, hypotheses);
    }

    /** Ne lève jamais d'exception : en cas de souci, c'est l'IA standard qui joue. */
    public AiAction decide(GameState state, String seatId, AiView view, Random random) {
        try {
            Optional<ShadowStrategy.Decision> decision = strategy.decide(state, seatId, random);
            if (decision.isPresent()) {
                log.info(decision.get().explanation());
                return decision.get().action();
            }
        } catch (RuntimeException e) {
            log.warn("Joueur de l'ombre : repli sur l'IA standard ({})", e.getMessage());
        }
        return fallback.decide(view, random);
    }

    /** Siège (identifiant de participant) vers joueur, puis style appris. */
    private Optional<PlayerStyle> styleOfSeat(String seatId) {
        try {
            List<?> rows = entityManager
                    .createNativeQuery("select player_id from game_participants where id = :id")
                    .setParameter("id", Long.valueOf(seatId))
                    .getResultList();
            if (rows.isEmpty() || rows.get(0) == null) {
                return Optional.empty();
            }
            return styleStore.find(((Number) rows.get(0)).longValue());
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }
}
