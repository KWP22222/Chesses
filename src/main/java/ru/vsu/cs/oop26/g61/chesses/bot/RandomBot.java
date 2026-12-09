package ru.vsu.cs.oop26.g61.chesses.bot;

import ru.vsu.cs.oop26.g61.chesses.Move;
import ru.vsu.cs.oop26.g61.chesses.Position;
import ru.vsu.cs.oop26.g61.chesses.engine.ChessEngine;
import java.util.List;
import java.util.Random;

public class RandomBot implements BotStrategy {
    private final Random random;

    public RandomBot(long seed) {
        this.random = new Random(seed);
    }

    @Override
    public Move chooseMove(Position position, ChessEngine engine) {
        List<Move> moves = engine.getLegalMoves(position);
        if (moves.isEmpty()) return null;
        return moves.get(random.nextInt(moves.size()));
    }

    @Override
    public String getName() {
        return "RandomBot";
    }
}