package ru.vsu.cs.oop26.g61.chesses.command;

import ru.vsu.cs.oop26.g61.chesses.exception.IllegalMoveException;

public interface Command {
    void execute() throws IllegalMoveException;
    void undo();
}
