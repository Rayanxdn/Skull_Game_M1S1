package fr.miage.skull.frontend.controller;

import fr.miage.skull.frontend.client.ApiException;
import fr.miage.skull.frontend.client.PlayerApiClient;
import fr.miage.skull.frontend.web.Avatars;
import fr.miage.skull.frontend.web.SessionKeys;
import jakarta.servlet.http.HttpSession;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

/**
 * Option « Mon compte » : le joueur change son pseudo et son avatar.
 * Option explicitement désactivée : cette classe n'est pas créée, donc /account répond 404.
 * L'id du compte vient toujours de la session ; le player-service vérifie le propriétaire et les valeurs.
 */
@Controller
@RequestMapping("/account")
@ConditionalOnProperty(name = "skull.options.mon-compte.enabled", havingValue = "true")
public class AccountController {

    private final PlayerApiClient api;

    public AccountController(PlayerApiClient api) {
        this.api = api;
    }

    @GetMapping
    public String account(HttpSession session, Model model) {
        Map<String, String> avatar = Avatars.parse(session.getAttribute(SessionKeys.AVATAR));
        model.addAttribute("emblems", Avatars.EMBLEMS);
        model.addAttribute("tones", Avatars.TONES);
        model.addAttribute("chosen", avatar != null ? avatar : Avatars.DEFAULT);
        try {
            model.addAttribute("email", api.getPlayer(playerId(session), token(session)).get("email"));
        } catch (ApiException e) {
            if (sessionRefused(e)) {
                return expired(session);
            }
            model.addAttribute("error", message(e, ""));
        }
        return "account";
    }

    @PostMapping("/pseudo")
    public String changePseudo(@RequestParam(defaultValue = "") String pseudo,
                               HttpSession session, RedirectAttributes redirect) {
        try {
            Map<String, Object> player =
                    api.updateProfile(playerId(session), pseudo.strip(), null, token(session));
            session.setAttribute(SessionKeys.PSEUDO, String.valueOf(player.get("pseudo")));
            // le jeton actuel contient encore l'ancien pseudo, et c'est lui que lit le game-service
            redirect.addFlashAttribute("success",
                    "Pseudo enregistré. Pour l'utiliser à la table, déconnecte-toi puis reconnecte-toi.");
        } catch (ApiException e) {
            if (sessionRefused(e)) {
                return expired(session);
            }
            redirect.addFlashAttribute("error", message(e, "pseudo"));
        }
        return "redirect:/account";
    }

    @PostMapping("/avatar")
    public String changeAvatar(@RequestParam(defaultValue = "") String emblem,
                               @RequestParam(defaultValue = "") String tone,
                               HttpSession session, RedirectAttributes redirect) {
        try {
            Map<String, Object> player =
                    api.updateProfile(playerId(session), null, emblem + "-" + tone, token(session));
            session.setAttribute(SessionKeys.AVATAR, player.get("avatar"));
            redirect.addFlashAttribute("success", "Avatar enregistré.");
        } catch (ApiException e) {
            if (sessionRefused(e)) {
                return expired(session);
            }
            redirect.addFlashAttribute("error", message(e, "avatar"));
        }
        return "redirect:/account";
    }

    private Long playerId(HttpSession session) {
        return (Long) session.getAttribute(SessionKeys.PLAYER_ID);
    }

    private String token(HttpSession session) {
        return (String) session.getAttribute(SessionKeys.TOKEN);
    }

    /** 401 : jeton expiré ; 403 : compte banni. Dans les deux cas la session ne sert plus à rien. */
    private boolean sessionRefused(ApiException e) {
        return e.getStatus() == 401 || e.getStatus() == 403;
    }

    private String expired(HttpSession session) {
        session.invalidate();
        return "redirect:/login?expired";
    }

    private String message(ApiException e, String field) {
        return switch (e.getStatus()) {
            case 400 -> e.getFieldErrors().getOrDefault(field, "Modification refusée.");
            case 503 -> "Le serveur est injoignable, réessaie plus tard.";
            default -> "Erreur inattendue (" + e.getStatus() + ").";
        };
    }
}
