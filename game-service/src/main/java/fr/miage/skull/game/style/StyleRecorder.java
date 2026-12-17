package fr.miage.skull.game.style;

import fr.miage.skull.game.engine.GamePhase;
import fr.miage.skull.game.engine.GameState;
import fr.miage.skull.game.engine.Move;
import fr.miage.skull.game.engine.MoveType;
import fr.miage.skull.game.engine.PlayerState;
import fr.miage.skull.game.entity.Game;
import fr.miage.skull.game.entity.GameParticipant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Observe les coups pendant les parties (en mémoire, par siège) et, à la fin d'une partie,
 * ajoute les compteurs au style des joueurs humains. L'écriture se fait dans une transaction
 * séparée et ne lève jamais d'exception : une panne ici ne touche pas la partie.
 */
@Component
@ConditionalOnProperty(name = "skull.options.shadow-ai.enabled", havingValue = "true")
public class StyleRecorder {

    private static final Logger log = LoggerFactory.getLogger(StyleRecorder.class);
    private static final int MAX_TRACKED_SEATS = 2000;

    /** Ce qu'un siège a fait pendant une partie. */
    static final class Tally {
        long decisions;   // coups pendant les enchères (surenchère ou retrait)
        long withdraws;
        long raises;
        long raiseTotal;  // somme des hausses
        long resolved;    // enchères menées jusqu'au bout du défi
        long lost;        // dont défis ratés
    }

    private final PlayerStyleRepository repository;
    private final TransactionTemplate transaction;
    private final Map<String, Tally> tallies = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Tally> eldest) {
            return size() > MAX_TRACKED_SEATS;
        }
    };

    public StyleRecorder(PlayerStyleRepository repository, PlatformTransactionManager transactionManager) {
        this.repository = repository;
        this.transaction = new TransactionTemplate(transactionManager);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** Appelé après chaque coup accepté par le moteur. */
    public synchronized void observe(GameState before, String playerId, Move move, GameState after) {
        if (before == null || after == null || move == null) {
            return;
        }
        if (before.phase() == GamePhase.BIDDING && (move.type() == MoveType.BID || move.type() == MoveType.PASS)) {
            Tally t = tally(playerId);
            t.decisions++;
            if (move.type() == MoveType.PASS) {
                t.withdraws++;
            } else if (move.bidAmount() != null) {
                t.raises++;
                t.raiseTotal += Math.max(0, move.bidAmount() - before.currentBid());
            }
        }
        if (before.phase() == GamePhase.CHALLENGE && before.challengerId() != null) {
            PlayerState was = before.player(before.challengerId()).orElse(null);
            PlayerState now = after.player(before.challengerId()).orElse(null);
            if (was != null && now != null) {
                if (now.lostDiscsCount() > was.lostDiscsCount()) {
                    Tally t = tally(before.challengerId());
                    t.resolved++;
                    t.lost++;
                } else if (now.points() > was.points()) {
                    tally(before.challengerId()).resolved++;
                }
            }
        }
    }

    /** Appelé une seule fois, quand la partie se termine. */
    public void flush(Game game) {
        try {
            Map<Long, Tally> humans = new HashMap<>();
            synchronized (this) {
                for (GameParticipant p : game.getParticipants()) {
                    Tally t = tallies.remove(String.valueOf(p.getId()));
                    if (!p.isAi() && p.getPlayerId() != null) {
                        humans.put(p.getPlayerId(), t != null ? t : new Tally());
                    }
                }
            }
            if (humans.isEmpty()) {
                return;
            }
            transaction.execute(status -> {
                humans.forEach((playerId, t) -> {
                    PlayerStyleEntity entity = repository.findById(playerId)
                            .orElseGet(() -> new PlayerStyleEntity(playerId));
                    entity.addGame(t);
                    repository.save(entity);
                });
                return null;
            });
        } catch (Exception e) {
            log.warn("Style des joueurs non enregistré pour la partie {} : {}", game.getId(), e.getMessage());
        }
    }

    Tally tally(String seatId) {
        return tallies.computeIfAbsent(seatId, k -> new Tally());
    }
}
