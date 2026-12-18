package fr.miage.skull.game.tournament;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TournamentMessageRepository
        extends JpaRepository<TournamentMessage, Long> {

    List<TournamentMessage>
        findTop100ByTournamentIdOrderByIdDesc(Long tournamentId);

    void deleteByTournamentId(Long tournamentId);
}
