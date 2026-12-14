package fr.miage.skull.ladder.repository;

import fr.miage.skull.ladder.entity.LadderGameResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LadderGameResultRepository extends JpaRepository<LadderGameResult, Long> {

    boolean existsByGameId(String gameId);

    Optional<LadderGameResult> findByGameId(String gameId);
}
