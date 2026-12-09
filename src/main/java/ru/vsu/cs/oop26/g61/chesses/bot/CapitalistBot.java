package ru.vsu.cs.oop26.g61.chesses.bot;

import ru.vsu.cs.oop26.g61.chesses.*;
import ru.vsu.cs.oop26.g61.chesses.figures.*;
import ru.vsu.cs.oop26.g61.chesses.engine.ChessEngine;
import java.util.*;

/**
 * Стратегия: максимизация материального преимущества.
 * Приоритет: взятие дорогих фигур, превращение пешек.
 */
public class CapitalistBot implements BotStrategy {
    private final Random random;

    public CapitalistBot(long seed) {
        this.random = new Random(seed);
    }

    @Override
    public Move chooseMove(Position position, ChessEngine engine) {
        List<Move> moves = engine.getLegalMoves(position);
        if (moves.isEmpty()) return null;

        // Сортируем ходы по "прибыльности"
        moves.sort(Comparator.comparingInt(this::moveValue).reversed());

        int bestValue = moveValue(moves.get(0));
        List<Move> bestMoves = moves.stream()
                .filter(m -> moveValue(m) == bestValue)
                .toList();

        return bestMoves.get(random.nextInt(bestMoves.size()));
    }

    private int moveValue(Move move) {
        int value = 0;
        if (move.inTarget() != null) {
            value += pieceValue(move.inTarget());
        }

        if (move.morphTo() != null) {
            value += 900;
        }

        return value;
    }

    private int pieceValue(Figure figure) {
        return switch (figure.getType()) {
            case PAWN -> 100;
            case KNIGHT -> 320;
            case BISHOP -> 330;
            case ROOK -> 500;
            case QUEEN -> 900;
            case KING -> 1000;
        };
    }

    @Override
    public String getName() {
        return "CapitalstBot";
    }
}