package ru.vsu.cs.oop26.g61.chesses.command;

import ru.vsu.cs.oop26.g61.chesses.Move;
import ru.vsu.cs.oop26.g61.chesses.Position;
import ru.vsu.cs.oop26.g61.chesses.engine.ChessEngine;
import ru.vsu.cs.oop26.g61.chesses.exception.IllegalMoveException;

public class MakeMoveCommand implements Command {
    private final ChessEngine engine;
    private final Position before;
    private final Move move;
    private Position after;

    public MakeMoveCommand(ChessEngine engine, Position before, Move move) {
        this.engine = engine;
        this.before = before;
        this.move = move;
    }

    @Override
    public void execute() throws IllegalMoveException {
        this.after = engine.makeMove(before, move);
    }

    @Override
    public void undo() {
        // Поскольку Position неизменяем, отмена просто возвращает состояние к before
    }

    public Position getAfter() { return after; }
    public Position getBefore() { return before; }
    public Move getMove() { return move; }
}
