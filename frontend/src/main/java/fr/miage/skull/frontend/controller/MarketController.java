package fr.miage.skull.frontend.controller;

import fr.miage.skull.frontend.client.ApiException;
import fr.miage.skull.frontend.client.MarketApiClient;
import fr.miage.skull.frontend.web.SessionKeys;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/market")
public class MarketController {

    private final MarketApiClient market;

    public MarketController(MarketApiClient market) {
        this.market = market;
    }

    @GetMapping
    public String shop(HttpSession session, Model model) {

        String token = token(session);

        if (token == null) {
            return "redirect:/login";
        }

        model.addAttribute("themes", List.of());
        model.addAttribute("available", List.of());

        try {
            model.addAttribute("themes",
                    market.listThemes(token));

            model.addAttribute("available",
                    market.availableThemes(token));

        } catch (ApiException e) {

            if (e.getStatus() == 401) {
                return expired(session);
            }

            model.addAttribute("error", message(e));
        }

        return "market";
    }

    @PostMapping("/purchase/{code}")
    public String purchase(
            @PathVariable String code,
            HttpSession session,
            RedirectAttributes redirect) {

        String token = token(session);

        if (token == null) {
            return "redirect:/login";
        }

        try {
            Map<String, Object> challenge =
                    market.startPurchase(code, token);

            redirect.addFlashAttribute("challenge", challenge);
            redirect.addFlashAttribute("selectedTheme", code);

        } catch (ApiException e) {

            if (e.getStatus() == 401) {
                return expired(session);
            }

            redirect.addFlashAttribute("error", message(e));
        }

        return "redirect:/market";
    }

    @PostMapping("/answer")
    public String answer(
            @RequestParam String challengeId,
            @RequestParam int answer,
            HttpSession session,
            RedirectAttributes redirect) {

        String token = token(session);

        if (token == null) {
            return "redirect:/login";
        }

        try {
            market.answer(challengeId, answer, token);

            redirect.addFlashAttribute(
                    "success",
                    "Bravo ! Le thème est débloqué pour tous les joueurs."
            );

        } catch (ApiException e) {

            if (e.getStatus() == 401) {
                return expired(session);
            }

            redirect.addFlashAttribute("error", message(e));
        }

        return "redirect:/market";
    }

    private String token(HttpSession session) {
        return (String) session.getAttribute(SessionKeys.TOKEN);
    }

    private String expired(HttpSession session) {
        session.invalidate();
        return "redirect:/login?expired";
    }

    private String message(ApiException e) {

        return switch (e.getStatus()) {
            case 403 -> "Cette action n'est pas autorisée.";
            case 404 -> "Thème ou défi introuvable.";
            case 409 -> "Ce thème est déjà disponible.";
            case 410 -> "Temps écoulé ! Relance un défi.";
            case 422 -> "Mauvaise réponse ! Retente ta chance.";
            case 503 -> "La boutique est temporairement indisponible.";
            default -> "Une erreur est survenue dans la boutique.";
        };
    }
}