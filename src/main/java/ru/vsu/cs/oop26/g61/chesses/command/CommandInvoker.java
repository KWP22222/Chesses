package ru.vsu.cs.oop26.g61.chesses.command;

import ru.vsu.cs.oop26.g61.chesses.Position;

import java.util.Stack;

public class CommandInvoker {
    private final Stack<MakeMoveCommand> history = new Stack<>();
    private final Stack<MakeMoveCommand> redoStack = new Stack<>();

    public void executeCommand(MakeMoveCommand cmd) {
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

    public Position redo() {
        if (!canRedo()) return null;
        MakeMoveCommand cmd = redoStack.pop();
        cmd.execute();
        history.push(cmd);
        return cmd.getAfter();
    }

    public Position getCurrentPosition() {
        return history.isEmpty() ? null : history.peek().getAfter();
    }
}
