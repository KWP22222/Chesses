package ru.vsu.cs.oop26.g61.chesses.tournament;

import ru.vsu.cs.oop26.g61.chesses.Color;
import ru.vsu.cs.oop26.g61.chesses.Move;
import ru.vsu.cs.oop26.g61.chesses.Position;
import ru.vsu.cs.oop26.g61.chesses.CreateDesk;
import ru.vsu.cs.oop26.g61.chesses.bot.BotStrategy;
import ru.vsu.cs.oop26.g61.chesses.engine.ChessEngine;
import ru.vsu.cs.oop26.g61.chesses.engine.GameStateEvaluator;
import ru.vsu.cs.oop26.g61.chesses.exception.IllegalMoveException;

import java.util.List;
import java.util.stream.IntStream;

/**
 * Проводит серию партий между двумя стратегиями.
 * Поддерживает последовательный и параллельный режимы.
 * Детерминированность: seed партии зависит от её номера,
 * поэтому parallel и sequential прогоны дают идентичный результат.
 */
public class Tournament {
    private final ChessEngine engine;
    private final BotFactory whiteBotFactory;
    private final BotFactory blackBotFactory;
    private final int gameCount;
    private final long baseSeed;

    @FunctionalInterface
    public interface BotFactory {
        BotStrategy create(long seed);
    }

    public record Stats(int whiteWins, int blackWins, int draws,
                        double avgMoves, double totalMs) {}

    public Tournament(ChessEngine engine, BotFactory white, BotFactory black,
                      int gameCount, long baseSeed) {
        this.engine = engine;
        this.whiteBotFactory = white;
        this.blackBotFactory = black;
        this.gameCount = gameCount;
        this.baseSeed = baseSeed;
    }

    /**
     * Запускает турнир.
     * @param parallel если true — партии считаются в параллельном пуле потоков
     */
    public Stats run(boolean parallel) {
        long start = System.nanoTime();

        IntStream range = IntStream.range(0, gameCount);
        if (parallel) {
            range = range.parallel();
        }

        List<SingleResult> results = range
                .mapToObj(i -> {
                    try {
                        return playSingleGame(baseSeed + i);
                    } catch (IllegalMoveException e) {
                        throw new RuntimeException(e);
                    }
                })
                .toList();

        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        int whiteWins = (int) results.stream().filter(r -> r.winner == Color.WHITE).count();
        int blackWins = (int) results.stream().filter(r -> r.winner == Color.BLACK).count();
        int draws = (int) results.stream().filter(r -> r.winner == null).count();
        double avgMoves = results.stream().mapToInt(r -> r.moves).average().orElse(0);

        return new Stats(whiteWins, blackWins, draws, avgMoves, elapsedMs);
    }

    private record SingleResult(Color winner, int moves) {}

    private SingleResult playSingleGame(long gameSeed) throws IllegalMoveException {
        BotStrategy whiteBot = whiteBotFactory.create(gameSeed);
        BotStrategy blackBot = blackBotFactory.create(gameSeed + 10_000);

        GameStateEvaluator evaluator = new GameStateEvaluator(engine);
        Position pos = CreateDesk.createInitialPosition();
        int moveCount = 0;
        final int MAX_MOVES = 120;

        while (moveCount < MAX_MOVES) {
            evaluator.recordPosition(pos);
            GameStateEvaluator.GameResult res = evaluator.evaluate(pos);

            if (res == GameStateEvaluator.GameResult.CHECKMATE) {
                return new SingleResult(pos.getActiveColor() == Color.WHITE ? Color.BLACK : Color.WHITE, moveCount);
            }
            if (res == GameStateEvaluator.GameResult.STALEMATE
                    || res == GameStateEvaluator.GameResult.DRAW_50_MOVES
                    || res == GameStateEvaluator.GameResult.DRAW_REPETITION) {
                return new SingleResult(null, moveCount);
            }

            BotStrategy bot = pos.getActiveColor() == Color.WHITE ? whiteBot : blackBot;
            Move move = bot.chooseMove(pos, engine);
            if (move == null) {
                return new SingleResult(null, moveCount);
            }
            pos = engine.makeMove(pos, move);
            moveCount++;
        }
        return new SingleResult(null, moveCount);
    }
}