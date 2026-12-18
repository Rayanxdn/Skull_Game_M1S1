package fr.miage.skull.frontend.controller;

import fr.miage.skull.frontend.client.ApiException;
import fr.miage.skull.frontend.client.LadderApiClient;
import fr.miage.skull.frontend.client.PlayerApiClient;
import fr.miage.skull.frontend.web.GameErrors;
import fr.miage.skull.frontend.web.GameViews;
import fr.miage.skull.frontend.web.SessionKeys;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pages front-end du Lot 3 : classement global et historique d'un joueur
 * avec possibilité de signaler un joueur rencontré dans une partie.
 */
@Controller
public class LadderController {

    static final int REASON_MAX = 300;

    private final LadderApiClient ladder;
    private final PlayerApiClient players;

    public LadderController(LadderApiClient ladder, PlayerApiClient players) {
        this.ladder = ladder;
        this.players = players;
    }

    private String token(HttpSession session) {
        return (String) session.getAttribute(SessionKeys.TOKEN);
    }

    private String expired(HttpSession session) {
        session.invalidate();
        return "redirect:/login?expired";
    }

    @GetMapping("/ranking")
    public String ranking(@RequestParam(defaultValue = "wins") String sort,
                          @RequestParam(defaultValue = "20") int limit,
                          HttpSession session,
                          Model model) {
        String normalizedSort = "ratio".equalsIgnoreCase(sort) ? "ratio" : "wins";
        model.addAttribute("sort", normalizedSort);
        model.addAttribute("limit", limit);
        model.addAttribute("currentPlayerId", session.getAttribute(SessionKeys.PLAYER_ID));

        try {
            List entries = ladder.getRanking(normalizedSort, limit, token(session));
            model.addAttribute("ranking", entries);
        } catch (ApiException e) {
            if (GameErrors.sessionExpired(e)) {
                return expired(session);
            }
            model.addAttribute("ranking", List.of());
            model.addAttribute("error", GameErrors.message(e));
        }
        return "ranking";
    }

    @GetMapping("/players/{id}/history")
    public String history(@PathVariable Long id,
                          HttpSession session,
                          Model model,
                          RedirectAttributes redirect) {
        Long me = (Long) session.getAttribute(SessionKeys.PLAYER_ID);
        model.addAttribute("targetPlayerId", id);
        model.addAttribute("currentPlayerId", me);

        try {
            List<?> games = ladder.getPlayerHistory(id, token(session));
            model.addAttribute("games", withDates(games));
            return "history";
        } catch (ApiException e) {
            if (GameErrors.sessionExpired(e)) {
                return expired(session);
            }
            redirect.addFlashAttribute("error", GameErrors.message(e));
            return "redirect:/ranking";
        }
    }

    /** Copie chaque partie en ajoutant « date » (heure de Paris), sans modifier la réponse du ladder. */
    static List<Map<String, Object>> withDates(List<?> games) {
        List<Map<String, Object>> rows = new ArrayList<>();
        if (games == null) {
            return rows;
        }
        for (Object g : games) {
            if (g instanceof Map<?, ?> m) {
                Map<String, Object> row = new LinkedHashMap<>();
                m.forEach((k, v) -> row.put(String.valueOf(k), v));
                row.put("date", GameViews.dateTime(m.get("finishedAt")));
                rows.add(row);
            }
        }
        return rows;
    }

    @PostMapping("/players/{id}/report")
    public String report(@PathVariable Long id,
                         @RequestParam Long reportedPlayerId,
                         @RequestParam(required = false) Long gameId,
                         @RequestParam(required = false) String reason,
                         HttpSession session,
                         RedirectAttributes redirect) {
        Long me = (Long) session.getAttribute(SessionKeys.PLAYER_ID);
        String text = reason == null ? "" : reason.strip();

        if (text.isEmpty() || text.length() > REASON_MAX) {
            redirect.addFlashAttribute("error",
                    "Indique un motif de signalement (" + REASON_MAX + " caractères au plus).");
            return "redirect:/players/" + id + "/history";
        }

        if (reportedPlayerId.equals(me)) {
            redirect.addFlashAttribute("error", "Tu ne peux pas te signaler toi-même.");
            return "redirect:/players/" + id + "/history";
        }

        try {
            players.reportPlayer(reportedPlayerId, text, gameId, token(session));
            redirect.addFlashAttribute("success",
                    "Signalement envoyé. Un administrateur va l'examiner.");
        } catch (ApiException e) {
            if (GameErrors.sessionExpired(e)) {
                return expired(session);
            }
            redirect.addFlashAttribute("error", e.getStatus() == 409
                    ? "Tu as déjà signalé ce joueur pour cette partie."
                    : GameErrors.message(e));
        }
        return "redirect:/players/" + id + "/history";
    }
}
