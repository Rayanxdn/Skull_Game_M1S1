package fr.miage.skull.ladder.repository;

import fr.miage.skull.ladder.entity.LadderPlayerStats;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LadderPlayerStatsRepository extends JpaRepository<LadderPlayerStats, Long> {

    Optional<LadderPlayerStats> findByPlayerId(Long playerId);

    List<LadderPlayerStats> findByGamesPlayedGreaterThanOrderByWinsDescGamesPlayedAsc(int minGames, Limit limit);

    List<LadderPlayerStats> findByGamesPlayedGreaterThan(int minGames);
}