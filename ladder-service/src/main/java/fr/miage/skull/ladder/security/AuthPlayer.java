package fr.miage.skull.ladder.security;

import java.util.List;

/** Identité reconstruite à partir des claims du jeton JWT. */
public record AuthPlayer(Long id, String email, String pseudo, List<String> roles) {
}
