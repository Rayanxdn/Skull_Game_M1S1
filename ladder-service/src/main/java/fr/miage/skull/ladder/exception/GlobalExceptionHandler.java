package fr.miage.skull.ladder.exception;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Intercepteur global des exceptions de {@code ladder-service} produisant des réponses
 * conformes au format {@link ProblemDetail} (RFC 7807).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Gère les exceptions lorsqu'une ressource demandée est introuvable en base de données.
     *
     * @param ex l'exception {@link EntityNotFoundException} levée
     * @return un objet {@link ProblemDetail} avec le statut HTTP 404 (Not Found)
     */
    @ExceptionHandler(EntityNotFoundException.class)
    public ProblemDetail handleResourceNotFoundException(EntityNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Ressource Introuvable");
        problem.setType(URI.create("https://api.skull.miage.fr/errors/not-found"));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    /**
     * Gère les exceptions lorsqu'un utilisateur authentifié tente d'accéder à une ressource
     * qui ne lui appartient pas sans disposer du rôle {@code ADMIN}.
     *
     * @param ex l'exception {@link AccessDeniedException} levée
     * @return un objet {@link ProblemDetail} avec le statut HTTP 403 (Forbidden)
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDeniedException(AccessDeniedException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
        problem.setTitle("Accès Refusé");
        problem.setType(URI.create("https://api.skull.miage.fr/errors/forbidden"));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    /**
     * Gère les exceptions liées à des paramètres ou arguments métier invalides
     * (ex. critère de tri ou limite invalide).
     *
     * @param ex l'exception {@link IllegalArgumentException} levée
     * @return un objet {@link ProblemDetail} avec le statut HTTP 400 (Bad Request)
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleBadRequestException(IllegalArgumentException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Requête Invalide");
        problem.setType(URI.create("https://api.skull.miage.fr/errors/bad-request"));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    /**
     * Gère les erreurs de validation des corps de requêtes annotés avec {@code @Valid}.
     *
     * @param ex l'exception {@link MethodArgumentNotValidException} contenant les erreurs par champ
     * @return un objet {@link ProblemDetail} avec le statut HTTP 400 (Bad Request) et la carte des champs invalides
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidationErrors(MethodArgumentNotValidException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "La requête contient des champs invalides"
        );
        problem.setTitle("Erreur de validation");
        problem.setType(URI.create("https://api.skull.miage.fr/errors/validation"));

        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.put(error.getField(), error.getDefaultMessage())
        );

        problem.setProperty("invalidParams", errors);
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    /**
     * Gère les corps de requête illisibles ou incomplets (JSON invalide, champ obligatoire absent).
     *
     * @param ex l'exception levée à la lecture du corps
     * @return un objet {@link ProblemDetail} avec le statut HTTP 400 (Bad Request)
     */
    @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadableBody(org.springframework.http.converter.HttpMessageNotReadableException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Corps de requête illisible ou incomplet");
        problem.setTitle("Requête Invalide");
        problem.setType(URI.create("https://api.skull.miage.fr/errors/bad-request"));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    /**
     * Filet de sécurité capturant toute exception inattendue afin d'éviter
     * d'exposer des détails techniques internes au client.
     *
     * @param ex l'exception générique non interceptée
     * @return un objet {@link ProblemDetail} avec le statut HTTP 500 (Internal Server Error)
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUncaughtException(Exception ex) {
        org.slf4j.LoggerFactory.getLogger(GlobalExceptionHandler.class).error("Erreur inattendue", ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Une erreur interne est survenue sur le serveur"
        );
        problem.setTitle("Erreur Interne");
        problem.setType(URI.create("https://api.skull.miage.fr/errors/internal-server-error"));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }
}
