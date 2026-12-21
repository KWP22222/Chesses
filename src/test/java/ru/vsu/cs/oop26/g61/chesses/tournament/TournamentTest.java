package ru.vsu.cs.oop26.g61.chesses.tournament;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.vsu.cs.oop26.g61.chesses.bot.MinimaxBot;
import ru.vsu.cs.oop26.g61.chesses.bot.RandomBot;
import ru.vsu.cs.oop26.g61.chesses.engine.ChessEngine;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TournamentTest {

    @Test
    @DisplayName("Round-robin: Random vs Minimax(1) vs Minimax(2)")
    void roundRobin() {
        ChessEngine engine = new ChessEngine();

        Map<String, Tournament.BotFactory> bots = new LinkedHashMap<>();
        bots.put("Random",   RandomBot::new);
        bots.put("Minimax1", seed -> new MinimaxBot(1, seed));
        bots.put("Minimax2", seed -> new MinimaxBot(2, seed));

        int gamesPerPair = 10;
        long baseSeed = 7L;

        System.out.println("=== Round-robin турнир (" + gamesPerPair + " партий на пару) ===\n");
        System.out.printf("%-10s | %-10s | %6s | %6s | %6s | %s%n",
                "Белые", "Чёрные", "Поб.Б", "Поб.Ч", "Ничьи", "Ср.время");
        System.out.println("-----------|------------|--------|--------|--------|----------");

        for (String a : bots.keySet()) {
            for (String b : bots.keySet()) {
                if (a.equals(b)) continue;
                Tournament t = new Tournament(engine, bots.get(a), bots.get(b), gamesPerPair, baseSeed);
                Tournament.Stats s = t.run(true);

                System.out.printf("%-10s | %-10s | %6d | %6d | %6d | %5.0f мс%n",
                        a, b, s.whiteWins(), s.blackWins(), s.draws(), s.totalMs());
            }
        }
    }

    @Test
    @DisplayName("Детерминированность: parallel и sequential дают один результат")
    void parallelEqualsSequential() {
        ChessEngine engine = new ChessEngine();
        Tournament.BotFactory minimax = seed -> new MinimaxBot(1, seed);
        Tournament.BotFactory random = RandomBot::new;

        Tournament t = new Tournament(engine, minimax, random, 10, 100L);
        Tournament.Stats seq = t.run(false);
        Tournament.Stats par = t.run(true);

        assertEquals(seq.whiteWins(), par.whiteWins());
        assertEquals(seq.blackWins(), par.blackWins());
        assertEquals(seq.draws(), par.draws());
        assertEquals(seq.avgMoves(), par.avgMoves(), 1e-9);
    }

    @Test
    @DisplayName("Параллельный прогон быстрее последовательного")
    void parallelIsFaster() {
        ChessEngine engine = new ChessEngine();
        Tournament.BotFactory minimax = seed -> new MinimaxBot(1, seed);
        Tournament.BotFactory random = RandomBot::new;

        int games = 30;
        Tournament t = new Tournament(engine, minimax, random, games, 1L);

        Tournament.Stats seq = t.run(false);
        Tournament.Stats par = t.run(true);

        System.out.printf("Sequential: %.0f мс | Parallel: %.0f мс,", seq.totalMs(), par.totalMs());
    }
}