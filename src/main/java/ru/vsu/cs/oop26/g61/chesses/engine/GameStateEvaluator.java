package ru.vsu.cs.oop26.g61.chesses.engine;

import ru.vsu.cs.oop26.g61.chesses.Position;
import ru.vsu.cs.oop26.g61.chesses.Move;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GameStateEvaluator {
    private final ChessEngine engine;
    private final Map<Position, Integer> positionHistory = new HashMap<>();

    public GameStateEvaluator(ChessEngine engine) {
        this.engine = engine;
    }

    public void recordPosition(Position position) {
        positionHistory.put(position, positionHistory.getOrDefault(position, 0) + 1);
    }

    public enum GameResult { ONGOING, CHECKMATE, STALEMATE, DRAW_50_MOVES, DRAW_REPETITION }

    public GameResult evaluate(Position position) {
        List<Move> legalMoves = engine.getLegalMoves(position);

        if (legalMoves.isEmpty()) {
            return engine.isInCheck(position) ? GameResult.CHECKMATE : GameResult.STALEMATE;
        }
        if (position.getHalfMoveClock() >= 100) { // 50 полных ходов = 100 полуходов
            return GameResult.DRAW_50_MOVES;
        }
        if (positionHistory.getOrDefault(position, 0) >= 3) {
            return GameResult.DRAW_REPETITION;
        }
        return GameResult.ONGOING;
    }
}