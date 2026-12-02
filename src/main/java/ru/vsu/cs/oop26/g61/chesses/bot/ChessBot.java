package ru.vsu.cs.oop26.g61.chesses.bot;

import ru.vsu.cs.oop26.g61.chesses.*;
import ru.vsu.cs.oop26.g61.chesses.exception.IllegalMoveException;
import ru.vsu.cs.oop26.g61.chesses.figures.*;
import ru.vsu.cs.oop26.g61.chesses.engine.ChessEngine;
import java.util.List;

public class ChessBot {
    private final ChessEngine engine;
    private final int searchDepth; // Рекомендуемо: 2 или 3

    public ChessBot(ChessEngine engine, int searchDepth) {
        this.engine = engine;
        this.searchDepth = searchDepth;
    }

    public Move findBestMove(Position position) {
        List<Move> moves = engine.getLegalMoves(position);
        if (moves.isEmpty()) return null;

        Color myColor = position.getActiveColor();

        // Параллельный перебор вариантов на первом уровне глубины
        return moves.parallelStream()
                .map(move -> {
                    Position newPos = null;
                    try {
                        newPos = engine.makeMove(position, move);
                    } catch (IllegalMoveException e) {
                        throw new RuntimeException(e);
                    }
                    int score = 0;
                    try {
                        score = minimax(newPos, searchDepth - 1, Integer.MIN_VALUE, Integer.MAX_VALUE, myColor);
                    } catch (IllegalMoveException e) {
                        throw new RuntimeException(e);
                    }
                    return new MoveScore(move, score);
                })
                .max((m1, m2) -> Integer.compare(m1.score, m2.score))
                .orElseThrow()
                .move;
    }

    private int minimax(Position position, int depth, int alpha, int beta, Color maximizingColor) throws IllegalMoveException {
        if (depth == 0) return evaluatePosition(position);

        List<Move> moves = engine.getLegalMoves(position);
        if (moves.isEmpty()) {
            return engine.isInCheck(position) ? (position.getActiveColor() == maximizingColor ? -100000 : 100000) : 0;
        }

        if (position.getActiveColor() == maximizingColor) {
            int maxEval = Integer.MIN_VALUE;
            for (Move move : moves) {
                int eval = minimax(engine.makeMove(position, move), depth - 1, alpha, beta, maximizingColor);
                maxEval = Math.max(maxEval, eval);
                alpha = Math.max(alpha, eval);
                if (beta <= alpha) break;
            }
            return maxEval;
        } else {
            int minEval = Integer.MAX_VALUE;
            for (Move move : moves) {
                int eval = minimax(engine.makeMove(position, move), depth - 1, alpha, beta, maximizingColor);
                minEval = Math.min(minEval, eval);
                beta = Math.min(beta, eval);
                if (beta <= alpha) break; // Альфа-бета отсечение
            }
            return minEval;
        }
    }

    private int evaluatePosition(Position position) {
        int score = 0;
        Board board = position.getBoard();
        for (int num = 1; num <= 8; num++) {
            for (char sy = 'a'; sy <= 'h'; sy++) {
                Figure figure = board.getFigureAt(new Cell(sy, num));
                if (figure != null) {
                    int value = switch (figure.getType()) {
                        case PAWN -> 10;
                        case KNIGHT, BISHOP -> 30;
                        case ROOK -> 50;
                        case QUEEN -> 90;
                        case KING -> 900;
                    };
                    score += (figure.getColor() == Color.WHITE) ? value : -value;
                }
            }
        }
        return score;
    }

    private record MoveScore(Move move, int score) {}
}