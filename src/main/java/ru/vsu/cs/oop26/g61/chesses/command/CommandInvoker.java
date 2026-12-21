package ru.vsu.cs.oop26.g61.chesses.command;

import ru.vsu.cs.oop26.g61.chesses.Color;
import ru.vsu.cs.oop26.g61.chesses.Move;
import ru.vsu.cs.oop26.g61.chesses.Position;
import ru.vsu.cs.oop26.g61.chesses.exception.IllegalMoveException;

import java.util.List;
import java.util.Stack;

public class CommandInvoker {
    private final Stack<MakeMoveCommand> history = new Stack<>();
    private final Stack<MakeMoveCommand> redoStack = new Stack<>();

    /** Результат группового отката/повтора. */
    public record UndoResult(Position position, int undoneHalfMoves) {}

    public void executeCommand(MakeMoveCommand cmd) throws IllegalMoveException {
        cmd.execute();
        history.push(cmd);
        redoStack.clear();
    }

    public boolean canUndo() { return !history.isEmpty(); }
    public boolean canRedo() { return !redoStack.isEmpty(); }

    /** Откат одного полухода (примитив паттерна Команда). */
    public Position undo() {
        if (!canUndo()) return null;
        MakeMoveCommand cmd = history.pop();
        redoStack.push(cmd);
        return history.isEmpty() ? cmd.getBefore() : history.peek().getAfter();
    }

    public Position redo() throws IllegalMoveException {
        if (!canRedo()) return null;
        MakeMoveCommand cmd = redoStack.pop();
        cmd.execute();
        history.push(cmd);
        return cmd.getAfter();
    }

    /** Откатывает полуходы, пока очередь не вернётся к цвету color. */
    public UndoResult undoUntilTurnOf(Color color) {
        int count = 0;
        Position current = null;
        while (canUndo()) {
            MakeMoveCommand cmd = history.pop();
            redoStack.push(cmd);
            count++;
            current = history.isEmpty() ? cmd.getBefore() : history.peek().getAfter();
            if (current.getActiveColor() == color) break;
        }
        return new UndoResult(current, count);
    }

    /** Повторяет полуходы, пока очередь не вернётся к цвету color. */
    public UndoResult redoUntilTurnOf(Color color) throws IllegalMoveException {
        int count = 0;
        Position current = null;
        while (canRedo()) {
            MakeMoveCommand cmd = redoStack.pop();
            cmd.execute();
            history.push(cmd);
            count++;
            current = cmd.getAfter();
            if (current.getActiveColor() == color) break;
        }
        return new UndoResult(current, count);
    }

    public Position getCurrentPosition() {
        return history.isEmpty() ? null : history.peek().getAfter();
    }

    public List<Move> getMoveHistory() {
        return history.stream().map(MakeMoveCommand::getMove).toList();
    }

    public int getRedoStackSize() {
        return redoStack.size();
    }
}