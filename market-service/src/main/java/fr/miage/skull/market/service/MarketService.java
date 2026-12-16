package fr.miage.skull.market.service;

import fr.miage.skull.market.domain.*;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MarketService {
    private final ThemeRepository themes;
    private final PurchasedThemeRepository purchased;
    private final ChallengeService challenges;

    public MarketService(ThemeRepository themes, PurchasedThemeRepository purchased, ChallengeService challenges) {
        this.themes = themes;
        this.purchased = purchased;
        this.challenges = challenges;
    }

    public List<Theme> catalogue() {
        return themes.findAll();
    }

    /** Thèmes de base + thèmes achetés (valables pour tous les joueurs). */
    public Set<String> availableCodes() {
        Set<String> codes = new TreeSet<>(BaseThemes.CODES);
        purchased.findAll().forEach(p -> codes.add(p.getCode()));
        return codes;
    }

    public Challenge startPurchase(String code, Long playerId) {
        Theme theme = themes.findById(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Thème inconnu"));
        if (availableCodes().contains(theme.getCode())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Thème déjà disponible");
        }
        return challenges.create(playerId, theme.getCode());
    }

    @Transactional
    public void answer(UUID challengeId, Long playerId, int answer) {
        Challenge ch = challenges.consume(challengeId, playerId);
        if (ch.getExpectedAnswer() != answer) {
            // le défi est déjà retiré : il est invalidé
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Mauvaise réponse");
        }
        purchased.save(new PurchasedTheme(ch.getThemeCode(), playerId, Instant.now()));
    }
}
