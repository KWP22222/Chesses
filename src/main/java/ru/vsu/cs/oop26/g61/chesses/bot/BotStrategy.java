package ru.vsu.cs.oop26.g61.chesses.bot;

import ru.vsu.cs.oop26.g61.chesses.Move;
import ru.vsu.cs.oop26.g61.chesses.Position;
import ru.vsu.cs.oop26.g61.chesses.engine.ChessEngine;

/**
 * Паттерн Стратегия: интерфейс для различных алгоритмов выбора хода.
 */
public interface BotStrategy {
    /**
     * Выбирает лучший ход для заданной позиции.
     * @return ход или null, если ходов нет (мат/пат)
     */
    Move chooseMove(Position position, ChessEngine engine);

    /**
     * Возвращает читаемое имя стратегии (для логов и вывода).
     */
    String getName();
}