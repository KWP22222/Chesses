package ru.vsu.cs.oop26.g61.chesses.figures;

import ru.vsu.cs.oop26.g61.chesses.Color;
import ru.vsu.cs.oop26.g61.chesses.FigureType;

public record King(Color color) implements Figure {
    @Override
    public char getSymbol() {
        return color == Color.WHITE ? 'K' : 'k';
    }

    @Override
    public FigureType getType() {
        return FigureType.KING;
    }

    @Override
    public Color getColor() {return color;}
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Figure other = (Figure) o;
        return color == other.getColor();
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(getClass(), color);
    }
}
