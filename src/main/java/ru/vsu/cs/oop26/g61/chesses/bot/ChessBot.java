package ru.vsu.cs.oop26.g61.chesses.bot;

import ru.vsu.cs.oop26.g61.chesses.*;
import ru.vsu.cs.oop26.g61.chesses.exception.IllegalMoveException;
import ru.vsu.cs.oop26.g61.chesses.figures.*;
import ru.vsu.cs.oop26.g61.chesses.engine.ChessEngine;

import java.util.*;
import java.util.concurrent.*;

/**
 * Шахматный бот с минимаксом, альфа-бета отсечением,
 * позиционной оценкой и воспроизводимым параллельным перебором.
 */
public class ChessBot {
    private final ChessEngine engine;
    private final int searchDepth;
    private final Random random;

    // Позиционные таблицы (centipawns). Индекс [rank][file], rank 0 = 1-я горизонталь.
    // Значения для белых; для чёрных зеркалятся по горизонтали.
    private static final int[][] PAWN_TABLE = {
            { 0,  0,  0,  0,  0,  0,  0,  0},
            {50, 50, 50, 50, 50, 50, 50, 50},
            {10, 10, 20, 30, 30, 20, 10, 10},
            { 5,  5, 10, 25, 25, 10,  5,  5},
            { 0,  0,  0, 20, 20,  0,  0,  0},
            { 5, -5,-10,  0,  0,-10, -5,  5},
            { 5, 10, 10,-20,-20, 10, 10,  5},
            { 0,  0,  0,  0,  0,  0,  0,  0}
    };
    private static final int[][] KNIGHT_TABLE = {
            {-50,-40,-30,-30,-30,-30,-40,-50},
            {-40,-20,  0,  0,  0,  0,-20,-40},
            {-30,  0, 10, 15, 15, 10,  0,-30},
            {-30,  5, 15, 20, 20, 15,  5,-30},
            {-30,  0, 15, 20, 20, 15,  0,-30},
            {-30,  5, 10, 15, 15, 10,  5,-30},
            {-40,-20,  0,  5,  5,  0,-20,-40},
            {-50,-40,-30,-30,-30,-30,-40,-50}
    };
    private static final int[][] BISHOP_TABLE = {
            {-20,-10,-10,-10,-10,-10,-10,-20},
            {-10,  0,  0,  0,  0,  0,  0,-10},
            {-10,  0,  5, 10, 10,  5,  0,-10},
            {-10,  5,  5, 10, 10,  5,  5,-10},
            {-10,  0, 10, 10, 10, 10,  0,-10},
            {-10, 10, 10, 10, 10, 10, 10,-10},
            {-10,  5,  0,  0,  0,  0,  5,-10},
            {-20,-10,-10,-10,-10,-10,-10,-20}
    };
    private static final int[][] KING_TABLE_MID = {
            {-30,-40,-40,-50,-50,-40,-40,-30},
            {-30,-40,-40,-50,-50,-40,-40,-30},
            {-30,-40,-40,-50,-50,-40,-40,-30},
            {-30,-40,-40,-50,-50,-40,-40,-30},
            {-20,-30,-30,-40,-40,-30,-30,-20},
            {-10,-20,-20,-20,-20,-20,-20,-10},
            { 20, 20,  0,  0,  0,  0, 20, 20},
            { 20, 30, 10,  0,  0, 10, 30, 20}
    };

    /**
     * Создаёт бота с фиксированным зерном для воспроизводимости.
     *
     * @param engine      движок шахмат
     * @param searchDepth глубина перебора (рекомендуется 2–4)
     * @param seed        зерно ГСЧ — один и тот же seed = одна и та же партия
     */
    public ChessBot(ChessEngine engine, int searchDepth, long seed) {
        this.engine = engine;
        this.searchDepth = searchDepth;
        this.random = new Random(seed);
    }

    /**
     * Находит лучший ход для текущей позиции.
     * Параллельный перебор на корневом уровне с детерминированной агрегацией.
     */
    public Move findBestMove(Position position) {
        List<Move> moves = new ArrayList<>(engine.getLegalMoves(position));
        if (moves.isEmpty()) return null;

        // Перемешиваем ходы — это даёт разнообразие при равных оценках,
        // но остаётся воспроизводимым благодаря seeded Random.
        Collections.shuffle(moves, random);

        Color myColor = position.getActiveColor();
        int numThreads = Runtime.getRuntime().availableProcessors();
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);

        try {
            // Запускаем оценку каждого хода параллельно
            List<Future<MoveScore>> futures = new ArrayList<>();
            for (Move move : moves) {
                futures.add(executor.submit(() -> {
                    Position newPos = engine.makeMove(position, move);
                    int score = minimax(newPos, searchDepth - 1,
                            Integer.MIN_VALUE + 1, Integer.MAX_VALUE - 1, myColor);
                    return new MoveScore(move, score);
                }));
            }

            // Собираем результаты в порядке исходного списка
            MoveScore best = null;
            for (Future<MoveScore> future : futures) {
                try {
                    MoveScore ms = future.get();
                    if (best == null || ms.score > best.score) {
                        best = ms;
                    }
                } catch (InterruptedException | ExecutionException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Ошибка параллельного перебора", e);
                }
            }
            return best == null ? null : best.move;
        } finally {
            executor.shutdown();
        }
    }

    private int minimax(Position position, int depth, int alpha, int beta, Color maximizingColor) throws IllegalMoveException {
        if (depth == 0) return evaluatePosition(position);

        List<Move> moves = engine.getLegalMoves(position);
        if (moves.isEmpty()) {
            return engine.isInCheck(position)
                    ? (position.getActiveColor() == maximizingColor ? -100_000 - depth : 100_000 + depth)
                    : 0;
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
                if (beta <= alpha) break;
            }
            return minEval;
        }
    }

    /**
     * Оценка позиции: материал + позиционные таблицы.
     */
    private int evaluatePosition(Position position) {
        int score = 0;
        Board board = position.getBoard();
        for (int num = 1; num <= 8; num++) {
            for (char sy = 'a'; sy <= 'h'; sy++) {
                Figure figure = board.getFigureAt(new Cell(sy, num));
                if (figure != null) {
                    int value = materialValue(figure) + positionalBonus(figure, sy, num);
                    score += (figure.getColor() == Color.WHITE) ? value : -value;
                }
            }
        }
        return score;
    }

    private int materialValue(Figure figure) {
        return switch (figure.getType()) {
            case PAWN -> 100;
            case KNIGHT -> 320;
            case BISHOP -> 330;
            case ROOK -> 500;
            case QUEEN -> 900;
            case KING -> 20_000;
        };
    }

    private int positionalBonus(Figure figure, char sy, int num) {
        int file = sy - 'a';
        int rankForTable = (figure.getColor() == Color.WHITE) ? (num - 1) : (8 - num);
        int[][] table = switch (figure.getType()) {
            case PAWN -> PAWN_TABLE;
            case KNIGHT -> KNIGHT_TABLE;
            case BISHOP -> BISHOP_TABLE;
            case KING -> KING_TABLE_MID;
            default -> null;
        };
        return table == null ? 0 : table[rankForTable][file];
    }

    private record MoveScore(Move move, int score) {}
}