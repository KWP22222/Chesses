package ru.vsu.cs.oop26.g61.chesses;

import ru.vsu.cs.oop26.g61.chesses.figures.*;

public class CreateDesk {

    /**
     * Создает начальную позицию шахматной партии.
     *
     * @return полностью инициализированный объект Position
     */
    public static Position createInitialPosition() {
        Board board = new Board();

        // Белые
        for (char file = 'a'; file <= 'h'; file++) {
            board.setFigureAt(new Cell(file, 2), new Pawn(Color.WHITE));
        }
        board.setFigureAt(new Cell('a', 1), new Rook(Color.WHITE));
        board.setFigureAt(new Cell('b', 1), new Knight(Color.WHITE));
        board.setFigureAt(new Cell('c', 1), new Bishop(Color.WHITE));
        board.setFigureAt(new Cell('d', 1), new Queen(Color.WHITE));
        board.setFigureAt(new Cell('e', 1), new King(Color.WHITE));
        board.setFigureAt(new Cell('f', 1), new Bishop(Color.WHITE));
        board.setFigureAt(new Cell('g', 1), new Knight(Color.WHITE));
        board.setFigureAt(new Cell('h', 1), new Rook(Color.WHITE));

        // Черные
        for (char file = 'a'; file <= 'h'; file++) {
            board.setFigureAt(new Cell(file, 7), new Pawn(Color.BLACK));
        }
        board.setFigureAt(new Cell('a', 8), new Rook(Color.BLACK));
        board.setFigureAt(new Cell('b', 8), new Knight(Color.BLACK));
        board.setFigureAt(new Cell('c', 8), new Bishop(Color.BLACK));
        board.setFigureAt(new Cell('d', 8), new Queen(Color.BLACK));
        board.setFigureAt(new Cell('e', 8), new King(Color.BLACK));
        board.setFigureAt(new Cell('f', 8), new Bishop(Color.BLACK));
        board.setFigureAt(new Cell('g', 8), new Knight(Color.BLACK));
        board.setFigureAt(new Cell('h', 8), new Rook(Color.BLACK));

        return new Position(
                board,
                Color.WHITE,          // Ход белых
                true,                 // Белые могут рокировать по короткой стороне
                true,                 // Белые могут рокировать по длинной стороне
                true,                 // Черные могут рокировать по короткой стороне
                true,                 // Черные могут рокировать по длинной стороне
                null,                 // Поле для взятия на проходе отсутствует
                0,                    // Счетчик полуходов для правила 50 ходов (сбрасывается при ходе пешкой или взятии)
                1                     // Номер полного хода (начинается с 1)
        );
    }
}