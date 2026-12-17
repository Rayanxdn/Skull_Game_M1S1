package fr.miage.skull.game.tournament;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TournamentEntryRepository extends JpaRepository<TournamentEntry, Long> {

    List<TournamentEntry> findByTournamentIdOrderByIdAsc(Long tournamentId);

    boolean existsByTournamentIdAndPlayerId(Long tournamentId, Long playerId);

    void deleteByTournamentIdAndPlayerId(Long tournamentId, Long playerId);

    void deleteByTournamentId(Long tournamentId);
}
