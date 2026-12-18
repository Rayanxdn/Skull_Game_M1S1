package fr.miage.skull.frontend.controller;

import fr.miage.skull.frontend.client.ApiException;
import fr.miage.skull.frontend.client.GameApiClient;
import fr.miage.skull.frontend.web.GameViews;
import fr.miage.skull.frontend.web.SessionKeys;
import jakarta.servlet.http.HttpSession;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/tournaments")
@ConditionalOnProperty(
        name = "skull.options.tournament.enabled",
        havingValue = "true",
        matchIfMissing = true)
public class TournamentController {

    private final GameApiClient api;

    public TournamentController(GameApiClient api) {
        this.api = api;
    }

    private String token(HttpSession session) {
        return (String) session.getAttribute(SessionKeys.TOKEN);
    }

    private Long playerId(HttpSession session) {
        return (Long) session.getAttribute(SessionKeys.PLAYER_ID);
    }

    @GetMapping
    public String list(HttpSession session, Model model) {
        try {
            model.addAttribute("tournaments",
                    api.listTournaments(token(session)));
        } catch (ApiException e) {
            if (e.getStatus() == 401) {
                return expired(session);
            }
            model.addAttribute("tournaments", List.of());
            model.addAttribute("error", message(e));
        }
        return "tournaments";
    }

    @PostMapping
    public String create(@RequestParam(defaultValue = "") String name,
                         HttpSession session,
                         RedirectAttributes redirect) {

        name = name.strip();

        if (name.isBlank() || name.length() > 60) {
            redirect.addFlashAttribute("error",
                    "Le nom doit contenir entre 1 et 60 caractères.");
            return "redirect:/tournaments";
        }

        try {
            Map<String, Object> tournament =
                    api.createTournament(name, token(session));

            return "redirect:/tournaments/" + tournament.get("id");

        } catch (ApiException e) {
            return failure(e, session, redirect, "/tournaments");
        }
    }

    @GetMapping("/{id}")
    public String show(@PathVariable Long id,
                       HttpSession session,
                       Model model,
                       RedirectAttributes redirect) {
        try {
            Map<String, Object> tournament =
                    api.getTournament(id, token(session));

            Long me = playerId(session);

            List<?> entries = tournament.get("entries") instanceof List<?> l
                    ? l : List.of();

            boolean registered = entries.stream().anyMatch(entry ->
                    entry instanceof Map<?, ?> map
                    && me != null
                    && me.equals(GameViews.asLong(map.get("playerId"))));

            boolean creator = me != null
                    && me.equals(GameViews.asLong(tournament.get("creatorId")));

            boolean registration =
                    "REGISTRATION".equals(tournament.get("status"));

            List<?> matches = tournament.get("matches") instanceof List<?> l
                    ? l : List.of();

            List<String> myGameIds = matches.stream()
                    .filter(m -> m instanceof Map<?, ?>)
                    .map(m -> (Map<?, ?>) m)
                    .filter(m -> m.get("playerIds") instanceof List<?> ids
                            && me != null
                            && ids.stream().anyMatch(
                                    player -> me.equals(GameViews.asLong(player))))
                    .map(m -> String.valueOf(m.get("gameId")))
                    .toList();

            model.addAttribute("myGameIds", myGameIds);
            model.addAttribute("tournament", tournament);
            model.addAttribute("entries", entries);
            model.addAttribute("me", me);
            model.addAttribute("registered", registered);
            model.addAttribute("creator", creator);
            model.addAttribute("registration", registration);
            model.addAttribute("canJoin",
                    registration && !registered && entries.size() < 24);
            model.addAttribute("canStart",
                    registration && creator && entries.size() >= 2);

            return "tournament";

        } catch (ApiException e) {
            return failure(e, session, redirect, "/tournaments");
        }
    }

    @PostMapping("/{id}/join")
    public String join(@PathVariable Long id,
                       HttpSession session,
                       RedirectAttributes redirect) {
        try {
            api.joinTournament(id, token(session));
            redirect.addFlashAttribute("success",
                    "Tu es inscrit au tournoi.");
            return "redirect:/tournaments/" + id;
        } catch (ApiException e) {
            return failure(e, session, redirect, "/tournaments/" + id);
        }
    }

    @PostMapping("/{id}/leave")
    public String leave(@PathVariable Long id,
                        HttpSession session,
                        RedirectAttributes redirect) {
        try {
            api.leaveTournament(id, token(session));
            redirect.addFlashAttribute("success",
                    "Tu as quitté le tournoi.");
            return "redirect:/tournaments";
        } catch (ApiException e) {
            return failure(e, session, redirect, "/tournaments/" + id);
        }
    }

    @PostMapping("/{id}/start")
    public String start(@PathVariable Long id,
                        HttpSession session,
                        RedirectAttributes redirect) {
        try {
            api.startTournament(id, token(session));
            return "redirect:/tournaments/" + id;
        } catch (ApiException e) {
            return failure(e, session, redirect, "/tournaments/" + id);
        }
    }

    private String expired(HttpSession session) {
        session.invalidate();
        return "redirect:/login?expired";
    }

    private String failure(ApiException e,
                           HttpSession session,
                           RedirectAttributes redirect,
                           String destination) {
        if (e.getStatus() == 401) {
            return expired(session);
        }

        redirect.addFlashAttribute("error", message(e));
        return "redirect:" + destination;
    }

    private String message(ApiException e) {
        return switch (e.getStatus()) {
            case 400 -> "La demande est invalide.";
            case 403 -> "Tu n'es pas autorisé à effectuer cette action.";
            case 404 -> "Tournoi introuvable ou option indisponible.";
            case 409 -> "Cette action n'est plus possible dans ce tournoi.";
            case 503 -> "Le service des tournois est indisponible.";
            default -> "Une erreur est survenue (" + e.getStatus() + ").";
        };
    }
}
