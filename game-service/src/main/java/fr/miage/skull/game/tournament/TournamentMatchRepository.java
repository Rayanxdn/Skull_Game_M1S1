package fr.miage.skull.game.tournament;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TournamentMatchRepository extends JpaRepository<TournamentMatch, Long> {

    List<TournamentMatch> findByTournamentIdOrderByRoundNumberAscTableIndexAsc(Long tournamentId);

    List<TournamentMatch> findByTournamentIdAndRoundNumber(Long tournamentId, int roundNumber);
}
