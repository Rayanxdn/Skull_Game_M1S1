package fr.miage.skull.game.repository;

import fr.miage.skull.game.entity.Game;
import fr.miage.skull.game.entity.GameStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Dépôt d'accès aux données JPA pour les entités {@link Game}.
 */
public interface GameRepository extends JpaRepository<Game, Long> {

    /**
     * Recherche les parties ayant un statut donné, triées de la plus récente à la plus ancienne.
     *
     * @param status statut recherché (ex. {@link GameStatus#OPEN})
     * @return liste triée des parties correspondantes
     */
    List<Game> findByStatusOrderByCreatedAtDesc(GameStatus status);

    /**
     * Recherche les parties ayant un statut donné dont le résultat n'a pas encore été
     * transmis avec succès au {@code ladder-service}.
     *
     * @param status statut de la partie (typiquement {@link GameStatus#FINISHED})
     * @return liste des parties en attente d'envoi au ladder
     */
    List<Game> findByStatusAndResultSentFalse(GameStatus status);
}
