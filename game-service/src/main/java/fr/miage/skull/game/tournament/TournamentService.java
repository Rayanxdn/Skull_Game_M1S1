package fr.miage.skull.game.tournament;

import fr.miage.skull.game.dto.CreateGameRequest;
import fr.miage.skull.game.dto.GameViewResponse;
import fr.miage.skull.game.entity.Game;
import fr.miage.skull.game.entity.GameStatus;
import fr.miage.skull.game.repository.GameRepository;
import fr.miage.skull.game.service.GameService;
import fr.miage.skull.game.tournament.TournamentDtos.EntryView;
import fr.miage.skull.game.tournament.TournamentDtos.MatchView;
import fr.miage.skull.game.tournament.TournamentDtos.TournamentView;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Option « tournoi » : élimination par manches.
 * <p>
 * Chaque manche répartit les joueurs encore en lice en tables de 6 au plus ; chaque table est une vraie partie
 * créée avec {@link GameService} (une IA complète la table s'il y a moins de 3 humains). Le vainqueur humain de
 * chaque table passe à la manche suivante, jusqu'à une table unique : la finale.
 * <p>
 * Le service n'existe que si {@code skull.options.tournament.enabled=true} et ne modifie aucune règle du jeu :
 * il se contente d'appeler les opérations normales de création, d'inscription et de démarrage d'une partie.
 */
@Service
@ConditionalOnProperty(name = "skull.options.tournament.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
@Transactional
public class TournamentService {

    public static final int MIN_PLAYERS = 2;
    public static final int MAX_PLAYERS = 24;
    public static final int MAX_TABLE_SIZE = 6;

    private final TournamentRepository tournamentRepository;
    private final TournamentEntryRepository entryRepository;
    private final TournamentMatchRepository matchRepository;
    private final GameRepository gameRepository;
    private final GameService gameService;
    private final TournamentMessageRepository messageRepository;

    private final Random random = new SecureRandom();

    /** Crée un tournoi ouvert aux inscriptions ; le créateur y est inscrit d'office. */
    public TournamentView create(String name, Long creatorId, String creatorName) {
        Tournament tournament = new Tournament();
        tournament.setName(name.trim());
        tournament.setCreatorId(creatorId);
        Tournament saved = tournamentRepository.save(tournament);
        entryRepository.save(new TournamentEntry(saved.getId(), creatorId, creatorName));
        return view(saved);
    }

    public TournamentView join(Long tournamentId, Long playerId, String displayName) {
        Tournament tournament = findOrThrow(tournamentId);
        if (tournament.getStatus() != TournamentStatus.REGISTRATION) {
            throw new IllegalStateException("Les inscriptions sont closes.");
        }
        if (entryRepository.existsByTournamentIdAndPlayerId(tournamentId, playerId)) {
            return view(tournament);
        }
        if (entryRepository.findByTournamentIdOrderByIdAsc(tournamentId).size() >= MAX_PLAYERS) {
            throw new IllegalStateException("Le tournoi est complet (" + MAX_PLAYERS + " joueurs).");
        }
        entryRepository.save(new TournamentEntry(tournamentId, playerId, displayName));
        return view(tournament);
    }

    /** Se désinscrire avant le lancement. Retourne {@code null} si le tournoi est supprimé faute de joueurs. */
    public TournamentView leave(Long tournamentId, Long playerId) {
        Tournament tournament = findOrThrow(tournamentId);
        if (tournament.getStatus() != TournamentStatus.REGISTRATION) {
            throw new IllegalStateException("Le tournoi est lancé : impossible de se désinscrire.");
        }
        if (!entryRepository.existsByTournamentIdAndPlayerId(tournamentId, playerId)) {
            throw new IllegalArgumentException("Vous n'êtes pas inscrit à ce tournoi.");
        }
        entryRepository.deleteByTournamentIdAndPlayerId(tournamentId, playerId);
        List<TournamentEntry> remaining = entryRepository.findByTournamentIdOrderByIdAsc(tournamentId);
        if (remaining.isEmpty()) {
            messageRepository.deleteByTournamentId(tournamentId);
            tournamentRepository.delete(tournament);
            return null;
        }
        if (playerId.equals(tournament.getCreatorId())) {
            tournament.setCreatorId(remaining.get(0).getPlayerId());
            tournamentRepository.save(tournament);
        }
        return view(tournament);
    }

    /** Lance la première manche (réservé au créateur). */
    public TournamentView start(Long tournamentId, Long requesterId) {
        Tournament tournament = tournamentRepository.findByIdForUpdate(tournamentId)
                .orElseThrow(() -> notFound(tournamentId));
        if (!requesterId.equals(tournament.getCreatorId())) {
            throw new AccessDeniedException("Seul le créateur du tournoi peut le lancer.");
        }
        if (tournament.getStatus() != TournamentStatus.REGISTRATION) {
            throw new IllegalStateException("Le tournoi est déjà lancé.");
        }
        List<TournamentEntry> entries = entryRepository.findByTournamentIdOrderByIdAsc(tournamentId);
        if (entries.size() < MIN_PLAYERS) {
            throw new IllegalStateException("Il faut au moins " + MIN_PLAYERS + " joueurs inscrits.");
        }
        startRound(tournament, entries);
        return view(tournament);
    }

    /**
     * Retourne le tournoi après avoir fait avancer ce qui peut l'être : si toutes les parties de la manche
     * sont terminées, les vainqueurs sont qualifiés et la manche suivante (ou la fin) est lancée.
     */
    public TournamentView get(Long tournamentId) {
        Tournament tournament = tournamentRepository.findByIdForUpdate(tournamentId)
                .orElseThrow(() -> notFound(tournamentId));
        advance(tournament);
        return view(tournament);
    }

    @Transactional(readOnly = true)
    public List<TournamentView> list() {
        return tournamentRepository.findAllByOrderByCreatedAtDesc().stream().map(this::view).toList();
    }

    // ------------------------------------------------------------------ manches

    private void startRound(Tournament tournament, List<TournamentEntry> qualifiers) {
        List<TournamentEntry> shuffled = new ArrayList<>(qualifiers);
        Collections.shuffle(shuffled, random);

        int count = shuffled.size();
        int tables = count <= MAX_TABLE_SIZE ? 1 : (count + MAX_TABLE_SIZE - 1) / MAX_TABLE_SIZE;
        List<List<TournamentEntry>> groups = new ArrayList<>();
        for (int i = 0; i < tables; i++) {
            groups.add(new ArrayList<>());
        }
        for (int i = 0; i < count; i++) {
            groups.get(i % tables).add(shuffled.get(i));
        }

        tournament.setStatus(TournamentStatus.IN_PROGRESS);
        tournament.setCurrentRound(tournament.getCurrentRound() + 1);
        tournamentRepository.save(tournament);

        for (int i = 0; i < tables; i++) {
            openTable(tournament, i, groups.get(i));
        }
    }

    /** Crée la partie de la table, y installe les joueurs et la démarre. */
    private void openTable(Tournament tournament, int tableIndex, List<TournamentEntry> group) {
        int seats = Math.max(3, group.size());
        TournamentEntry host = group.get(0);

        GameViewResponse game = gameService.createGame(
                new CreateGameRequest(seats, seats - group.size(), null, null),
                host.getPlayerId(), host.getDisplayName());
        for (int i = 1; i < group.size(); i++) {
            TournamentEntry guest = group.get(i);
            gameService.joinGame(game.id(), null, guest.getPlayerId(), guest.getDisplayName());
        }
        gameService.startGame(game.id(), host.getPlayerId());

        TournamentMatch match = new TournamentMatch();
        match.setTournamentId(tournament.getId());
        match.setRoundNumber(tournament.getCurrentRound());
        match.setTableIndex(tableIndex);
        match.setGameId(game.id());
        match.setPlayerIds(group.stream().map(e -> String.valueOf(e.getPlayerId()))
                .collect(Collectors.joining(",")));
        matchRepository.save(match);
    }

    private void advance(Tournament tournament) {
        if (tournament.getStatus() != TournamentStatus.IN_PROGRESS) {
            return;
        }
        List<TournamentMatch> round =
                matchRepository.findByTournamentIdAndRoundNumber(tournament.getId(), tournament.getCurrentRound());

        boolean allFinished = true;
        for (TournamentMatch match : round) {
            if (match.isFinished()) {
                continue;
            }
            Game game = gameRepository.findById(match.getGameId()).orElse(null);
            if (game == null) {
                match.setFinished(true);          // partie supprimée : table sans vainqueur
            } else if (game.getStatus() == GameStatus.FINISHED) {
                match.setFinished(true);
                match.setWinnerPlayerId(game.getWinnerId());   // vide si une IA a gagné
            } else {
                allFinished = false;
                continue;
            }
            matchRepository.save(match);
        }
        if (!allFinished) {
            return;
        }

        List<Long> winners = round.stream()
                .map(TournamentMatch::getWinnerPlayerId)
                .filter(id -> id != null)
                .toList();

        List<TournamentEntry> entries = entryRepository.findByTournamentIdOrderByIdAsc(tournament.getId());
        List<TournamentEntry> qualifiers = new ArrayList<>();
        for (TournamentEntry entry : entries) {
            if (entry.isEliminated()) {
                continue;
            }
            if (winners.contains(entry.getPlayerId())) {
                qualifiers.add(entry);
            } else {
                entry.setEliminated(true);
                entryRepository.save(entry);
            }
        }

        boolean wasFinal = round.size() == 1;
        if (wasFinal || qualifiers.size() <= 1) {
            finish(tournament, qualifiers);
        } else {
            startRound(tournament, qualifiers);
        }
    }

    private void finish(Tournament tournament, List<TournamentEntry> qualifiers) {
        tournament.setStatus(TournamentStatus.FINISHED);
        if (qualifiers.size() == 1) {
            tournament.setWinnerPlayerId(qualifiers.get(0).getPlayerId());
            tournament.setWinnerName(qualifiers.get(0).getDisplayName());
        }
        tournamentRepository.save(tournament);
    }

    // -------------------------------------------------------------------- vues

    private TournamentView view(Tournament tournament) {
        List<TournamentEntry> entries = entryRepository.findByTournamentIdOrderByIdAsc(tournament.getId());
        Map<Long, String> names = new HashMap<>();
        entries.forEach(e -> names.put(e.getPlayerId(), e.getDisplayName()));

        List<EntryView> entryViews = entries.stream()
                .map(e -> new EntryView(e.getPlayerId(), e.getDisplayName(), e.isEliminated()))
                .toList();

        List<MatchView> matchViews = matchRepository
                .findByTournamentIdOrderByRoundNumberAscTableIndexAsc(tournament.getId()).stream()
                .map(m -> {
                    List<Long> ids = Arrays.stream(m.getPlayerIds().split(",")).map(Long::valueOf).toList();
                    List<String> playerNames = ids.stream().map(id -> names.getOrDefault(id, "?")).toList();
                    String winner = m.getWinnerPlayerId() == null ? null : names.get(m.getWinnerPlayerId());
                    return new MatchView(m.getRoundNumber(), m.getTableIndex(), m.getGameId(),
                            ids, playerNames, m.isFinished(), winner);
                })
                .toList();

        return new TournamentView(tournament.getId(), tournament.getName(), tournament.getStatus(),
                tournament.getCurrentRound(), tournament.getCreatorId(), tournament.getWinnerName(),
                entryViews, matchViews);
    }

    private Tournament findOrThrow(Long id) {
        return tournamentRepository.findById(id).orElseThrow(() -> notFound(id));
    }

    private EntityNotFoundException notFound(Long id) {
        return new EntityNotFoundException("Tournoi introuvable : " + id);
    }
}
