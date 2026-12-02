package ru.vsu.cs.oop26.g61.chesses;

import ru.vsu.cs.oop26.g61.chesses.exception.IllegalMoveException;

public class Main {
    public static void main(String[] args) throws IllegalMoveException {
        InteractiveGame game = new InteractiveGame(args);
        game.start();
    }
}