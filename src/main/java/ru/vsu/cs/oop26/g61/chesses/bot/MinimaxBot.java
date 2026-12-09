package ru.vsu.cs.oop26.g61.chesses.bot;

import ru.vsu.cs.oop26.g61.chesses.*;
import ru.vsu.cs.oop26.g61.chesses.exception.IllegalMoveException;
import ru.vsu.cs.oop26.g61.chesses.figures.*;
import ru.vsu.cs.oop26.g61.chesses.engine.ChessEngine;

import java.util.*;
import java.util.concurrent.*;

public class MinimaxBot implements BotStrategy {
    private final int searchDepth;
    private final Random random;

    public MinimaxBot(int searchDepth, long seed) {
        this.searchDepth = searchDepth;
        this.random = new Random(seed);
    }

    @Override
    public String getName() {
        return "MinimaxBot(depth=" + searchDepth + ")";
    }

    @Override
    public Move chooseMove(Position position, ChessEngine engine) {
        List<Move> moves = new ArrayList<>(engine.getLegalMoves(position));
        if (moves.isEmpty()) return null;

        Collections.shuffle(moves, random);

        Color myColor = position.getActiveColor();
        int numThreads = Runtime.getRuntime().availableProcessors();
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);

        try {
            List<Future<MoveScore>> futures = new ArrayList<>();
            for (Move move : moves) {
                futures.add(executor.submit(() -> {
                    Position newPos = engine.makeMove(position, move);
                    int score = minimax(newPos, searchDepth - 1,
                            Integer.MIN_VALUE + 1, Integer.MAX_VALUE - 1, myColor, engine);
                    return new MoveScore(move, score);
                }));
            }

            MoveScore best = null;
            for (Future<MoveScore> future : futures) {
                try {
                    MoveScore ms = future.get();
                    if (best == null || ms.score > best.score) {
                        best = ms;
                    }
                } catch (InterruptedException | ExecutionException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                }
            }
            return best == null ? null : best.move;
        } finally {
            executor.shutdown();
        }
    }

    private int minimax(Position position, int depth, int alpha, int beta,
                        Color maximizingColor, ChessEngine engine) throws IllegalMoveException {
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
                int eval = minimax(engine.makeMove(position, move), depth - 1,
                        alpha, beta, maximizingColor, engine);
                maxEval = Math.max(maxEval, eval);
                alpha = Math.max(alpha, eval);
                if (beta <= alpha) break;
            }
            return maxEval;
        } else {
            int minEval = Integer.MAX_VALUE;
            for (Move move : moves) {
                int eval = minimax(engine.makeMove(position, move), depth - 1,
                        alpha, beta, maximizingColor, engine);
                minEval = Math.min(minEval, eval);
                beta = Math.min(beta, eval);
                if (beta <= alpha) break;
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
                        case PAWN -> 100;
                        case KNIGHT -> 320;
                        case BISHOP -> 330;
                        case ROOK -> 500;
                        case QUEEN -> 900;
                        case KING -> 20_000;
                    };
                    score += (figure.getColor() == Color.WHITE) ? value : -value;
                }
            }
        }
        return score;
    }

    private record MoveScore(Move move, int score) {}
}