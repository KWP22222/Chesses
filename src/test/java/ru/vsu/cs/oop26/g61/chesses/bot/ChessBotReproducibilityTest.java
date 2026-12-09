package ru.vsu.cs.oop26.g61.chesses.bot;

import org.junit.jupiter.api.Test;
import ru.vsu.cs.oop26.g61.chesses.*;
import ru.vsu.cs.oop26.g61.chesses.engine.ChessEngine;
import ru.vsu.cs.oop26.g61.chesses.exception.IllegalMoveException;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ChessBotReproducibilityTest {

    /**
     * Один и тот же seed должен давать одну и ту же партию.
     */
    @Test
    void sameSeedProducesSameGame() throws IllegalMoveException {
        List<String> game1 = playGame(42L, 10);
        List<String> game2 = playGame(42L, 10);
        assertEquals(game1, game2, "Партии с одинаковым seed должны совпадать");
    }

    /**
     * Разные seed должны давать разные партии (с высокой вероятностью).
     */
    @Test
    void differentSeedsProduceDifferentGames() throws IllegalMoveException {
        List<String> game1 = playGame(42L, 10);
        List<String> game2 = playGame(123L, 10);
        assertNotEquals(game1, game2, "Партии с разными seed должны различаться");
    }

    /**
     * Полный прогон партии без единого вывода в консоль.
     */
    @Test
    void fullGameFromFixedSeed() throws IllegalMoveException {
        List<String> moves = playGame(7L, 50);
        assertFalse(moves.isEmpty(), "Партия должна содержать ходы");
    }

    private List<String> playGame(long seed, int maxMoves) throws IllegalMoveException {
        ChessEngine engine = new ChessEngine();
        MinimaxBot botWhite = new MinimaxBot(2, seed);
        MinimaxBot botBlack = new MinimaxBot( 2, seed + 1);
        Position pos = CreateDesk.createInitialPosition();
        List<String> moves = new ArrayList<>();

        for (int i = 0; i < maxMoves; i++) {
            List<Move> legal = engine.getLegalMoves(pos);
            if (legal.isEmpty()) break;

            MinimaxBot current = (pos.getActiveColor() == Color.WHITE) ? botWhite : botBlack;
            Move move = current.chooseMove(pos, engine);
            if (move == null) break;

            moves.add(serialize(move));
            pos = engine.makeMove(pos, move);
        }
        return moves;
    }

    private String serialize(Move m) {
        String s = "" + m.from().symbol() + m.from().num() + m.to().symbol() + m.to().num();
        if (m.morphTo() != null) s += m.morphTo().name().charAt(0);
        return s;
    }
}