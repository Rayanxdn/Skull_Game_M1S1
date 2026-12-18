package fr.miage.skull.game.tournament;

import fr.miage.skull.game.entity.Game;
import fr.miage.skull.game.entity.GameStatus;
import fr.miage.skull.game.repository.GameRepository;
import fr.miage.skull.game.tournament.TournamentDtos.MatchView;
import fr.miage.skull.game.tournament.TournamentDtos.TournamentView;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Tournoi sur H2 avec le vrai game-service ; les parties sont terminées à la main pour ne pas dépendre du hasard. */
@SpringBootTest(properties = "skull.options.tournament.enabled=true")
@Transactional
class TournamentServiceTest {

    @Autowired TournamentService service;
    @Autowired GameRepository gameRepository;

    /** Crée un tournoi dont le créateur est le joueur 1, puis inscrit les joueurs 2..count. */
    private TournamentView registered(int count) {
        TournamentView view = service.create("Coupe de Noël", 1L, "J1");
        for (long id = 2; id <= count; id++) {
            view = service.join(view.id(), id, "J" + id);
        }
        return view;
    }

    private void finish(Long gameId, Long winnerPlayerId) {
        Game game = gameRepository.findById(gameId).orElseThrow();
        game.setStatus(GameStatus.FINISHED);
        game.setWinnerId(winnerPlayerId);
        gameRepository.save(game);
    }

    private static List<MatchView> round(TournamentView view, int round) {
        return view.matches().stream().filter(m -> m.round() == round).toList();
    }

    @Test
    void creation_leCreateurEstInscritEtLesInscriptionsSontOuvertes() {
        TournamentView view = service.create("Coupe", 1L, "J1");

        assertEquals(TournamentStatus.REGISTRATION, view.status());
        assertEquals(1, view.entries().size());
        assertEquals(0, view.currentRound());
    }

    @Test
    void inscription_estIdempotente() {
        TournamentView view = registered(3);

        view = service.join(view.id(), 2L, "J2");

        assertEquals(3, view.entries().size());
    }

    @Test
    void lancement_reserveAuCreateurEtDemandeDeuxJoueurs() {
        TournamentView alone = service.create("Seul", 1L, "J1");
        assertThrows(IllegalStateException.class, () -> service.start(alone.id(), 1L));

        TournamentView two = registered(2);
        assertThrows(AccessDeniedException.class, () -> service.start(two.id(), 2L));
    }

    @Test
    void desinscription_supprimeLeTournoiVideEtTransmetLeRole() {
        TournamentView view = registered(2);

        TournamentView after = service.leave(view.id(), 1L);
        assertEquals(2L, after.creatorId());

        assertNull(service.leave(view.id(), 2L));
        assertTrue(service.list().stream().noneMatch(t -> t.id().equals(view.id())));
    }

    @Test
    void deuxJoueurs_uneTableCompleteeParUneIA() {
        TournamentView started = service.start(registered(2).id(), 1L);

        assertEquals(TournamentStatus.IN_PROGRESS, started.status());
        assertEquals(1, started.matches().size());
        Game game = gameRepository.findById(started.matches().get(0).gameId()).orElseThrow();
        assertEquals(GameStatus.IN_PROGRESS, game.getStatus());
        assertEquals(3, game.getParticipants().size());
        assertEquals(1, game.getParticipants().stream().filter(p -> p.isAi()).count());
    }

    @Test
    void inscriptionRefuseeUneFoisLeTournoiLance() {
        TournamentView started = service.start(registered(3).id(), 1L);

        assertThrows(IllegalStateException.class, () -> service.join(started.id(), 9L, "J9"));
        assertThrows(IllegalStateException.class, () -> service.leave(started.id(), 2L));
        assertThrows(IllegalStateException.class, () -> service.start(started.id(), 1L));
    }

    @Test
    void septJoueurs_deuxTables_puisFinale_etVainqueur() {
        TournamentView started = service.start(registered(7).id(), 1L);

        List<MatchView> first = round(started, 1);
        assertEquals(2, first.size());
        assertEquals(7, first.stream().mapToInt(m -> m.playerIds().size()).sum());

        // tant que les parties ne sont pas finies, rien n'avance
        assertEquals(1, service.get(started.id()).currentRound());

        // chaque table désigne son premier humain vainqueur
        Long winnerA = first.get(0).playerIds().get(0);
        Long winnerB = first.get(1).playerIds().get(0);
        finish(first.get(0).gameId(), winnerA);
        finish(first.get(1).gameId(), winnerB);

        TournamentView secondRound = service.get(started.id());
        assertEquals(2, secondRound.currentRound());
        List<MatchView> finalTable = round(secondRound, 2);
        assertEquals(1, finalTable.size());
        assertTrue(finalTable.get(0).playerIds().containsAll(List.of(winnerA, winnerB)));
        assertEquals(5, secondRound.entries().stream().filter(e -> e.eliminated()).count());

        finish(finalTable.get(0).gameId(), winnerB);

        TournamentView over = service.get(started.id());
        assertEquals(TournamentStatus.FINISHED, over.status());
        assertEquals("J" + winnerB, over.winnerName());
    }

    @Test
    void treizeJoueurs_troisTables_aucunJoueurPerdu() {
        TournamentView started = service.start(registered(13).id(), 1L);

        List<MatchView> first = round(started, 1);
        assertEquals(3, first.size());
        assertEquals(13, first.stream().mapToInt(m -> m.playerIds().size()).sum());
        assertTrue(first.stream().allMatch(m -> m.playerIds().size() >= 4 && m.playerIds().size() <= 5));
    }

    @Test
    void finaleGagneeParUneIA_tournoiTermineSansVainqueurHumain() {
        TournamentView started = service.start(registered(2).id(), 1L);

        finish(started.matches().get(0).gameId(), null);

        TournamentView over = service.get(started.id());
        assertEquals(TournamentStatus.FINISHED, over.status());
        assertNull(over.winnerName());
    }

    @Test
    void tournoiInconnu_404() {
        assertThrows(jakarta.persistence.EntityNotFoundException.class, () -> service.get(999_999L));
    }
}
