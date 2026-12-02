package ru.vsu.cs.oop26.g61.chesses.command;

import ru.vsu.cs.oop26.g61.chesses.Move;
import ru.vsu.cs.oop26.g61.chesses.Position;
import ru.vsu.cs.oop26.g61.chesses.exception.IllegalMoveException;


import java.util.List;
import java.util.Stack;

public class CommandInvoker {
    private final Stack<MakeMoveCommand> history = new Stack<>();
    private final Stack<MakeMoveCommand> redoStack = new Stack<>();

    public void executeCommand(MakeMoveCommand cmd) throws IllegalMoveException {
        cmd.execute();
        history.push(cmd);
        redoStack.clear(); // Очистка redo при новом ходе
    }

    public boolean canUndo() {
        return !history.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public Position undo() {
        if (!canUndo()) return null;
        MakeMoveCommand cmd = history.pop();
        cmd.undo();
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

    public Position getCurrentPosition() {
        return history.isEmpty() ? null : history.peek().getAfter();
    }

    /**
     * Возвращает список всех ходов из истории.
     */
    public List<Move> getMoveHistory() {
        return history.stream().map(MakeMoveCommand::getMove).toList();
    }

    /**
     * Возвращает размер стека redo.
     */
    public int getRedoStackSize() {
        return redoStack.size();
    }
}
