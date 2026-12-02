package ru.vsu.cs.oop26.g61.chesses.notation;

import ru.vsu.cs.oop26.g61.chesses.*;
import ru.vsu.cs.oop26.g61.chesses.engine.ChessEngine;
import java.util.List;

public class NotationService {
    private final ChessEngine engine;

    public NotationService(ChessEngine engine) {
        this.engine = engine;
    }

    public String moveToNotation(Move move) {
        StringBuilder sb = new StringBuilder();
        sb.append(move.from().symbol()).append(move.from().num());
        sb.append(move.to().symbol()).append(move.to().num());
        if (move.morphTo() != null) {
            sb.append(move.morphTo().toString().toLowerCase().charAt(0)); // q, r, b, n
        }
        return sb.toString();
    }

    public Move parseMove(Position position, String notation) {
        if (notation.length() < 4) throw new IllegalArgumentException("Неверная нотация: " + notation);

        Cell from = new Cell(notation.charAt(0), Character.getNumericValue(notation.charAt(1)));
        Cell to = new Cell(notation.charAt(2), Character.getNumericValue(notation.charAt(3)));

        FigureType morphTo;
        if (notation.length() == 5) {
            char promo = notation.charAt(4);
            morphTo = switch (promo) {
                case 'q' -> FigureType.QUEEN;
                case 'r' -> FigureType.ROOK;
                case 'b' -> FigureType.BISHOP;
                case 'n' -> FigureType.KNIGHT;
                default -> null;
            };
        } else {
            morphTo = null;
        }

        return engine.getLegalMoves(position).stream()
                .filter(m -> m.from().equals(from) && m.to().equals(to) &&
                        (morphTo == null || m.morphTo() == morphTo))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Ход " + notation + " недопустим в данной позиции"));
    }
}