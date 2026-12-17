package fr.miage.skull.ladder.repository;

import fr.miage.skull.ladder.entity.LadderParticipantResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LadderParticipantResultRepository extends JpaRepository<LadderParticipantResult, Long> {

    List<LadderParticipantResult> findByPlayerIdAndAiFalseOrderByGameResult_FinishedAtDesc(Long playerId);
}