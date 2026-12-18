package fr.miage.skull.game.style;

import fr.miage.skull.game.engine.GameEngine;
import fr.miage.skull.game.engine.GameState;
import fr.miage.skull.game.engine.Move;
import fr.miage.skull.game.engine.SkullGameEngine;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Random;

/**
 * Enveloppe le moteur de règles pour regarder les coups des vraies parties. Elle ne change aucun résultat :
 * le moteur répond exactement comme avant, et une erreur de l'observation est ignorée.
 */
@Component
@Primary
@ConditionalOnProperty(name = "skull.options.shadow-ai.enabled", havingValue = "true")
public class StyleObservingEngine implements GameEngine {

    private final SkullGameEngine delegate;
    private final StyleRecorder recorder;

    public StyleObservingEngine(SkullGameEngine delegate, StyleRecorder recorder) {
        this.delegate = delegate;
        this.recorder = recorder;
    }

    @Override
    public GameState initGame(List<PlayerSetup> players) {
        return delegate.initGame(players);
    }

    @Override
    public GameState applyMove(GameState state, String playerId, Move move, Random random) {
        GameState after = delegate.applyMove(state, playerId, move, random);
        try {
            recorder.observe(state, playerId, move, after);
        } catch (RuntimeException ignored) {
            // l'apprentissage du style ne doit jamais gêner une partie
        }
        return after;
    }
}
