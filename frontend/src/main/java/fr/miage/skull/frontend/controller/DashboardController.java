package fr.miage.skull.frontend.controller;

import fr.miage.skull.frontend.client.ApiException;
import fr.miage.skull.frontend.client.GameApiClient;
import fr.miage.skull.frontend.client.LadderApiClient;
import fr.miage.skull.frontend.web.GameErrors;
import fr.miage.skull.frontend.web.GameViews;
import fr.miage.skull.frontend.web.SessionKeys;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Controller
public class DashboardController {

    private final GameApiClient games;
    private final LadderApiClient ladder;

    public DashboardController(GameApiClient games) {
        this(games, null);
    }

    @Autowired
    public DashboardController(GameApiClient games, LadderApiClient ladder) {
        this.games = games;
        this.ladder = ladder;
    }

    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(required = false) String forbidden,
                            HttpSession session, Model model) {
        model.addAttribute("pseudo", session.getAttribute(SessionKeys.PSEUDO));
        if (forbidden != null) {
            model.addAttribute("error", "Cette page est réservée aux administrateurs.");
        }
        String token = (String) session.getAttribute(SessionKeys.TOKEN);
        Long me = (Long) session.getAttribute(SessionKeys.PLAYER_ID);

        List open = new ArrayList();
        List mine = new ArrayList();
        List finished = new ArrayList();
        try {
            List openGames = games.listGames("OPEN", token);
            if (openGames != null) {
                for (Object item : openGames) {
                    if (item instanceof Map g) {
                        open.add(openRow(g, me));
                    }
                }
            }

            List inProgressGames = games.listGames("IN_PROGRESS", token);
            if (inProgressGames != null) {
                for (Object item : inProgressGames) {
                    if (item instanceof Map g && GameViews.seatOf(g, me) != null) {
                        mine.add(openRow(g, me));
                    }
                }
            }

            List finishedGames = games.listGames("FINISHED", token);
            if (finishedGames != null) {
                for (Object item : finishedGames) {
                    if (item instanceof Map g && GameViews.tookPart(g, me)) {
                        finished.add(historyRow(g, me));
                    }
                }
            }
        } catch (ApiException e) {
            if (GameErrors.sessionExpired(e)) {
                session.invalidate();
                return "redirect:/login?expired";
            }
            model.addAttribute("error", "Impossible de charger les parties. " + GameErrors.message(e));
        }

        long wins = 0;
        for (Object item : finished) {
            if (item instanceof Map h && Boolean.TRUE.equals(h.get("won"))) {
                wins++;
            }
        }

        Map stats = new HashMap();
        stats.put("games", finished.size());
        stats.put("wins", wins);
        stats.put("ratio", finished.isEmpty() ? 0 : Math.round(wins * 100.0 / finished.size()));

        model.addAttribute("games", open);
        model.addAttribute("myGames", mine);
        model.addAttribute("history", finished);
        model.addAttribute("stats", stats);
        return "dashboard";
    }

    private Map openRow(Map game, Long me) {
        Map row = new HashMap();
        row.put("id", GameViews.asLong(game.get("id")));
        row.put("creator", GameViews.creatorName(game));
        row.put("players", GameViews.players(game).size());
        row.put("max", GameViews.asInt(game.get("maxPlayers")));
        row.put("ai", GameViews.asInt(game.get("aiCount")));
        row.put("joined", GameViews.seatOf(game, me) != null);
        return row;
    }

    private Map historyRow(Map game, Long me) {
        Map seat = GameViews.seatOfAccount(game, me);
        boolean forfeited = seat != null && Boolean.TRUE.equals(seat.get("forfeited"));
        boolean won = !forfeited && me != null && Objects.equals(me, GameViews.asLong(game.get("winnerId")));
        Map row = new HashMap();
        row.put("id", GameViews.asLong(game.get("id")));
        row.put("date", GameViews.date(game.get("createdAt")));
        row.put("won", won);
        row.put("result", won ? "Victoire" : forfeited ? "Abandon" : "Défaite");
        row.put("points", seat != null ? GameViews.asInt(seat.get("points")) : 0);
        return row;
    }
}