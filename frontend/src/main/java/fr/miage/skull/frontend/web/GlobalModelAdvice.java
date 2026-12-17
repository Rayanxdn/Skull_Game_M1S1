package fr.miage.skull.frontend.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

/** Ajoute à toutes les pages l'état de connexion, utilisé par la barre de navigation. */
@ControllerAdvice
public class GlobalModelAdvice {

    private final boolean monCompte;

    public GlobalModelAdvice(@Value("${skull.options.mon-compte.enabled:false}") boolean monCompte) {
        this.monCompte = monCompte;
    }

    @ModelAttribute
    public void connectionState(HttpServletRequest request, Model model) {
        HttpSession session = request.getSession(false);
        boolean loggedIn = session != null && session.getAttribute(SessionKeys.TOKEN) != null;
        model.addAttribute("loggedIn", loggedIn);
        model.addAttribute("monCompte", monCompte);
        if (monCompte && loggedIn) {
            model.addAttribute("currentAvatar", Avatars.parse(session.getAttribute(SessionKeys.AVATAR)));
        }
        if (loggedIn) {
            model.addAttribute("currentPseudo", session.getAttribute(SessionKeys.PSEUDO));
            Object roles = session.getAttribute(SessionKeys.ROLES);
            model.addAttribute("isAdmin", roles instanceof List<?> l && l.contains("ADMIN"));
        } else {
            model.addAttribute("isAdmin", false);
        }
    }
}
