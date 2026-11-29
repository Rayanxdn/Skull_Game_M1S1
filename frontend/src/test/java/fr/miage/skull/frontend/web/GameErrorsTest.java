package fr.miage.skull.frontend.web;

import fr.miage.skull.frontend.client.ApiException;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests unitaires de GameErrors : message affiché au joueur pour chaque erreur du game-service. */
class GameErrorsTest {

    private ApiException erreur(int status, String message) {
        return new ApiException(status, message, Map.of());
    }

    @Test
    void partieIntrouvablePour404() {
        assertEquals("Partie introuvable.", GameErrors.message(erreur(404, "détail technique")));
    }

    @Test
    void serveurInjoignablePour503() {
        assertEquals("Le serveur de jeu est injoignable, réessaie plus tard.",
                GameErrors.message(erreur(503, "Connection refused")));
    }

    @Test
    void lesMessagesDuGameServiceSontRepris_pour400403Et409() {
        assertEquals("La partie est complète.", GameErrors.message(erreur(409, "La partie est complète.")));
        assertEquals("Ce n'est pas votre tour.", GameErrors.message(erreur(400, "Ce n'est pas votre tour.")));
        assertEquals("Accès refusé.", GameErrors.message(erreur(403, "Accès refusé.")));
    }

    @Test
    void actionRefuseeSiLeGameServiceNEnvoieAucunMessage() {
        assertEquals("Action refusée.", GameErrors.message(erreur(400, null)));
        assertEquals("Action refusée.", GameErrors.message(erreur(409, null)));
    }

    @Test
    void erreurInattendueAvecLeCodePourLesAutresCas() {
        assertEquals("Erreur inattendue (500).", GameErrors.message(erreur(500, "NullPointerException")));
    }

    @Test
    void sessionExpireeSeulementPour401() {
        assertTrue(GameErrors.sessionExpired(erreur(401, "jeton expiré")));
        assertFalse(GameErrors.sessionExpired(erreur(403, "refusé")));
        assertFalse(GameErrors.sessionExpired(erreur(400, "invalide")));
    }
}
