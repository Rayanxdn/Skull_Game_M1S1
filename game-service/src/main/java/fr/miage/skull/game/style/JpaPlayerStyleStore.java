package fr.miage.skull.game.style;

import fr.miage.skull.game.ai.PlayerStyle;
import fr.miage.skull.game.ai.PlayerStyleStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Style appris, lu en base. Remplace la version vide quand l'option « Joueur de l'ombre » est activée. */
@Component
@Primary
@ConditionalOnProperty(name = "skull.options.shadow-ai.enabled", havingValue = "true")
public class JpaPlayerStyleStore implements PlayerStyleStore {

    private final PlayerStyleRepository repository;

    public JpaPlayerStyleStore(PlayerStyleRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<PlayerStyle> find(Long playerId) {
        if (playerId == null) {
            return Optional.empty();
        }
        return repository.findById(playerId).map(PlayerStyleEntity::toStyle);
    }
}
