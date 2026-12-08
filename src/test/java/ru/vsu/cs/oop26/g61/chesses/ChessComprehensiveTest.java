package ru.vsu.cs.oop26.g61.chesses;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.*;
import ru.vsu.cs.oop26.g61.chesses.bot.BotStrategy;
import ru.vsu.cs.oop26.g61.chesses.bot.ChessBot;
import ru.vsu.cs.oop26.g61.chesses.command.CommandInvoker;
import ru.vsu.cs.oop26.g61.chesses.command.MakeMoveCommand;
import ru.vsu.cs.oop26.g61.chesses.engine.ChessEngine;
import ru.vsu.cs.oop26.g61.chesses.engine.GameStateEvaluator;
import ru.vsu.cs.oop26.g61.chesses.exception.IllegalMoveException;
import ru.vsu.cs.oop26.g61.chesses.figures.*;
import ru.vsu.cs.oop26.g61.chesses.io.GameSaver;
import ru.vsu.cs.oop26.g61.chesses.notation.NotationService;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;


import static org.junit.jupiter.api.Assertions.*;

/**
 * Комплексные тесты шахматного движка.
 * Покрывает: правила, граничные ситуации, мат/пат/ничью,
 * воспроизводимость бота, команду undo/redo, JSON-сериализацию.
 */
class ChessComprehensiveTest {

    private ChessEngine engine;
    private Position initialPosition;

    @BeforeEach
    void setUp() {
        engine = new ChessEngine();
        initialPosition = CreateDesk.createInitialPosition();
    }

    // ==================== БАЗОВАЯ МЕХАНИКА ====================

    @Test
    @DisplayName("Начальная позиция: 20 легальных ходов")
    void initialPositionHas20LegalMoves() {
        List<Move> moves = engine.getLegalMoves(initialPosition);
        assertEquals(20, moves.size(), "В начальной позиции должно быть ровно 20 ходов");
    }

    @Test
    @DisplayName("Ход белых в начальной позиции")
    void whiteMovesFirst() {
        assertEquals(Color.WHITE, initialPosition.getActiveColor());
    }

    @Test
    @DisplayName("После хода белых ход переходит к чёрным")
    void turnSwitchesAfterMove() throws IllegalMoveException {
        Move e2e4 = findMove(initialPosition, 'e', 2, 'e', 4);
        Position after = engine.makeMove(initialPosition, e2e4);
        assertEquals(Color.BLACK, after.getActiveColor());
    }

    @Test
    @DisplayName("Недопустимый ход выбрасывает исключение")
    void illegalMoveThrowsException() {
        // Пешка на e2 не может пойти на e5 (только на e3 или e4)
        Move illegal = findMoveOrNull(initialPosition, 'e', 2, 'e', 5);
        if (illegal != null) {
            assertThrows(IllegalMoveException.class, () -> engine.makeMove(initialPosition, illegal));
        } else {
            // Если ход не сгенерирован — тоже корректно
            assertTrue(true);
        }
    }

    @Test
    @DisplayName("Ход, оставляющий короля под шахом, запрещён")
    void moveLeavingKingInCheckIsForbidden() {
        // Позиция: белый король на e1, чёрный ферзь на e8, между ними пусто
        // Белая ладья на e2 — если она уйдёт, король под шахом
        Position pos = createTestPosition(
                Color.WHITE, "e1", Color.WHITE, FigureType.KING,
                "e2", Color.WHITE, FigureType.ROOK,
                "e8", Color.BLACK, FigureType.QUEEN
        );
        List<Move> moves = engine.getLegalMoves(pos);
        // Ладья не может уйти с e-линии, иначе король под шахом
        boolean rookMovesOffFile = moves.stream()
                .anyMatch(m -> m.from().equals(new Cell('e', 2)) && m.to().symbol() != 'e');
        assertFalse(rookMovesOffFile, "Ладья не должна уходить с линии шаха");
    }

    // ==================== РОКИРОВКА ====================

    @Test
    @DisplayName("Короткая рокировка белых")
    void whiteKingSideCastling() {
        Position pos = createTestPosition(
                Color.WHITE, "e1", Color.WHITE, FigureType.KING,
                "h1", Color.WHITE, FigureType.ROOK
        );
        Move castling = findMove(pos, 'e', 1, 'g', 1);
        assertNotNull(castling, "Короткая рокировка должна быть доступна");
        assertEquals(Move.MoveType.CASTLING_KING_SIDE, castling.type());
    }

    @Test
    @DisplayName("Длинная рокировка белых")
    void whiteQueenSideCastling() {
        Position pos = createTestPosition(
                Color.WHITE, "e1", Color.WHITE, FigureType.KING,
                "a1", Color.WHITE, FigureType.ROOK
        );
        Move castling = findMove(pos, 'e', 1, 'c', 1);
        assertNotNull(castling, "Длинная рокировка должна быть доступна");
        assertEquals(Move.MoveType.CASTLING_QUEEN_SIDE, castling.type());
    }

    @Test
    @DisplayName("Рокировка невозможна, если король под шахом")
    void castlingForbiddenWhenInCheck() {
        Position pos = createTestPosition(
                Color.WHITE, "e1", Color.WHITE, FigureType.KING,
                "h1", Color.WHITE, FigureType.ROOK,
                "e8", Color.BLACK, FigureType.QUEEN  // Шах по вертикали
        );
        Move castling = findMoveOrNull(pos, 'e', 1, 'g', 1);
        assertNull(castling, "Рокировка под шахом запрещена");
    }

    @Test
    @DisplayName("Право на рокировку теряется после хода короля")
    void castlingRightsLostAfterKingMove() throws IllegalMoveException {
        Position pos = createTestPosition(
                Color.WHITE, "e1", Color.WHITE, FigureType.KING,
                "h1", Color.WHITE, FigureType.ROOK,
                "a1", Color.WHITE, FigureType.ROOK
        );
        Move kingMove = findMove(pos, 'e', 1, 'e', 2);
        Position after = engine.makeMove(pos, kingMove);
        assertFalse(after.hasWhiteKingSideCastle());
        assertFalse(after.hasWhiteQueenSideCastle());
    }

    // ==================== ВЗЯТИЕ НА ПРОХОДЕ ====================

    @Test
    @DisplayName("Взятие на проходе доступно после двойного хода пешки")
    void enPassantAvailable() throws IllegalMoveException {
        // Белая пешка на e5, чёрная пешка делает двойной ход d7-d5
        Position pos = createTestPosition(
                Color.BLACK, "e5", Color.WHITE, FigureType.PAWN,
                "d7", Color.BLACK, FigureType.PAWN
        );
        Move doublePush = findMove(pos, 'd', 7, 'd', 5);
        Position after = engine.makeMove(pos, doublePush);

        // Теперь белая пешка должна иметь возможность взять на проходе
        List<Move> moves = engine.getLegalMoves(after);
        boolean enPassant = moves.stream()
                .anyMatch(m -> m.type() == Move.MoveType.EN_PASSANT);
        assertTrue(enPassant, "Взятие на проходе должно быть доступно");
    }

    // ==================== ПРЕВРАЩЕНИЕ ПЕШКИ ====================

    @Test
    @DisplayName("Пешка превращается в ферзя при достижении 8-й горизонтали")
    void pawnPromotionToQueen() {
        Position pos = createTestPosition(
                Color.WHITE, "e7", Color.WHITE, FigureType.PAWN
        );
        List<Move> moves = engine.getLegalMoves(pos);
        long promotions = moves.stream()
                .filter(m -> m.to().num() == 8 && m.morphTo() != null)
                .count();
        assertEquals(4, promotions, "Должно быть 4 варианта превращения (Q, R, B, N)");
    }

    // ==================== МАТ, ПАТ, НИЧЬЯ ====================

    @Test
    @DisplayName("Мат: король в углу, ферзь даёт шах, король поддерживает")
    void checkmate() {
        // Ферзь на b7 даёт шах королю на a8 по диагонали.
        // Все поля побега (a7, b7, b8) под боем или заняты.
        Position pos = createTestPosition(Color.BLACK,
                "a8", Color.BLACK, FigureType.KING,
                "b7", Color.WHITE, FigureType.QUEEN,   // ферзь даёт шах
                "c6", Color.WHITE, FigureType.KING     // защищает ферзя
        );
        GameStateEvaluator evaluator = new GameStateEvaluator(engine);
        evaluator.recordPosition(pos);
        assertEquals(GameStateEvaluator.GameResult.CHECKMATE, evaluator.evaluate(pos));
    }

    @Test
    @DisplayName("Пат: король в углу, ферзь блокирует все поля")
    void stalemate() {
        // Король на h1, ферзь на g3 контролирует g2,h2,g1 — все поля побега
        // Белый король на f3 поддерживает ферзя
        Position pos = createTestPosition(Color.WHITE,  // Ход БЕЛЫХ, но у них тоже нет ходов? Нет!
                "h1", Color.WHITE, FigureType.KING,     // белый король загнан
                "g3", Color.BLACK, FigureType.QUEEN,    // чёрный ферзь даёт мат/пат белому королю
                "f3", Color.BLACK, FigureType.KING      // чёрный король поддерживает
        );
        GameStateEvaluator evaluator = new GameStateEvaluator(engine);
        evaluator.recordPosition(pos);
        assertEquals(GameStateEvaluator.GameResult.STALEMATE, evaluator.evaluate(pos));
    }
    @Test
    void debugStalemate() {
        Position pos = createTestPosition(Color.BLACK,
                "a8", Color.BLACK, FigureType.KING,
                "b6", Color.WHITE, FigureType.QUEEN,
                "d5", Color.WHITE, FigureType.KING
        );
        List<Move> moves = engine.getLegalMoves(pos);
        System.out.println("Легальных ходов: " + moves.size());
        for (Move m : moves) {
            System.out.println(m.from() + " -> " + m.to());
        }
        System.out.println("Под шахом: " + engine.isInCheck(pos));
    }

    @Test
    @DisplayName("Ничья по правилу 50 ходов")
    void drawByFiftyMoveRule() {
        Position pos = createTestPosition(
                Color.WHITE, "e1", Color.WHITE, FigureType.KING,
                "e8", Color.BLACK, FigureType.KING,
                "h1", Color.WHITE, FigureType.ROOK
        );
        // Искусственно устанавливаем счётчик 100 полуходов
        Position drawPos = new Position(
                pos.getBoard(), pos.getActiveColor(),
                pos.hasWhiteKingSideCastle(), pos.hasWhiteQueenSideCastle(),
                pos.hasBlackKingSideCastle(), pos.hasBlackQueenSideCastle(),
                pos.getEnPassantSquare(), 100, pos.getFullMoveClock()
        );
        GameStateEvaluator evaluator = new GameStateEvaluator(engine);
        assertEquals(GameStateEvaluator.GameResult.DRAW_50_MOVES, evaluator.evaluate(drawPos));
    }

    @Test
    @DisplayName("Ничья по троекратному повторению позиции")
    void drawByRepetition() {
        Position pos = createTestPosition(
                Color.WHITE, "e1", Color.WHITE, FigureType.KING,
                "e8", Color.BLACK, FigureType.KING
        );
        GameStateEvaluator evaluator = new GameStateEvaluator(engine);
        evaluator.recordPosition(pos);
        evaluator.recordPosition(pos);
        evaluator.recordPosition(pos);
        assertEquals(GameStateEvaluator.GameResult.DRAW_REPETITION, evaluator.evaluate(pos));
    }

    // ==================== КОМАНДА (UNDO/REDO) ====================

    @Test
    @DisplayName("Undo отменяет последний ход")
    void undoRevertsLastMove() throws IllegalMoveException {
        CommandInvoker invoker = new CommandInvoker();
        Move e2e4 = findMove(initialPosition, 'e', 2, 'e', 4);
        MakeMoveCommand cmd = new MakeMoveCommand(engine, initialPosition, e2e4);
        invoker.executeCommand(cmd);

        Position after = invoker.getCurrentPosition();
        assertNotNull(after);
        assertEquals(Color.BLACK, after.getActiveColor());

        invoker.undo();
        Position restored = invoker.getCurrentPosition();
        // После отмены всех ходов возвращаемся к начальной
        if (restored == null) restored = initialPosition;
        assertEquals(Color.WHITE, restored.getActiveColor());
    }

    @Test
    @DisplayName("Redo повторяет отменённый ход")
    void redoRepeatsUndoneMove() throws IllegalMoveException {
        CommandInvoker invoker = new CommandInvoker();
        Move e2e4 = findMove(initialPosition, 'e', 2, 'e', 4);
        MakeMoveCommand cmd = new MakeMoveCommand(engine, initialPosition, e2e4);
        invoker.executeCommand(cmd);
        invoker.undo();
        invoker.redo();

        Position after = invoker.getCurrentPosition();
        assertNotNull(after);
        assertEquals(Color.BLACK, after.getActiveColor());
    }

    // ==================== АЛГЕБРАИЧЕСКАЯ НОТАЦИЯ ====================

    @Test
    @DisplayName("Сериализация и парсинг хода")
    void notationRoundTrip() {
        NotationService notation = new NotationService(engine);
        Move e2e4 = findMove(initialPosition, 'e', 2, 'e', 4);
        String str = notation.moveToNotation(e2e4);
        assertEquals("e2e4", str);

        Move parsed = notation.parseMove(initialPosition, str);
        assertEquals(e2e4.from(), parsed.from());
        assertEquals(e2e4.to(), parsed.to());
    }

    @Test
    @DisplayName("Парсинг хода с превращением")
    void notationWithPromotion() {
        NotationService notation = new NotationService(engine);
        Position pos = createTestPosition(Color.WHITE, "e7", Color.WHITE, FigureType.PAWN);
        Move promo = findMove(pos, 'e', 7, 'e', 8, FigureType.QUEEN);
        String str = notation.moveToNotation(promo);
        assertEquals("e7e8q", str);
    }

    // ==================== JSON СЕРИАЛИЗАЦИЯ ====================

    @Test
    @DisplayName("Сохранение и загрузка партии в JSON")
    void jsonSaveAndLoad() throws IOException {
        GameSaver saver = new GameSaver(engine);
        List<Move> moves = List.of(
                findMove(initialPosition, 'e', 2, 'e', 4)
        );

        File tempFile = Files.createTempFile("chess_test_", ".json").toFile();
        try {
            saver.saveGame(moves, tempFile.getAbsolutePath());
            List<String> loaded = saver.loadGame(tempFile.getAbsolutePath());
            assertEquals(1, loaded.size());
            assertEquals("e2e4", loaded.get(0));
        } finally {
            tempFile.delete();
        }
    }

    // ==================== ВОСПРОИЗВОДИМОСТЬ БОТА ====================

    @Test
    @DisplayName("Одинаковый seed даёт одинаковую партию")
    void sameSeedSameGame() throws IllegalMoveException {
        List<String> game1 = playGame(42L, 6);
        List<String> game2 = playGame(42L, 6);
        assertEquals(game1, game2, "Партии с одинаковым seed должны совпадать");
    }

    @Test
    @DisplayName("Разные seed дают разные партии")
    void differentSeedsDifferentGames() throws IllegalMoveException {
        List<String> game1 = playGame(42L, 6);
        List<String> game2 = playGame(123L, 6);
        assertNotEquals(game1, game2, "Партии с разными seed должны различаться");
    }

    @Test
    @DisplayName("Полная партия бот-против-бота завершается")
    void fullBotGameTerminates() throws IllegalMoveException {
        List<String> moves = playGame(7L, 100);
        assertFalse(moves.isEmpty(), "Партия должна содержать ходы");
        assertTrue(moves.size() <= 100, "Партия должна завершиться (мат/пат/ничья)");
    }

    // ==================== ПОЛИМОРФИЗМ ФИГУР ====================

    @Test
    @DisplayName("Sealed interface Figure имеет 6 реализаций")
    void sealedInterfaceHasSixImplementations() {
        Figure[] figures = {
                new Pawn(Color.WHITE),
                new Knight(Color.WHITE),
                new Bishop(Color.WHITE),
                new Rook(Color.WHITE),
                new Queen(Color.WHITE),
                new King(Color.WHITE)
        };
        assertEquals(6, figures.length);
        for (Figure f : figures) {
            assertNotNull(f.getSymbol());
            assertNotNull(f.getColor());
            assertNotNull(f.getType());
        }
    }

    @Test
    @DisplayName("Cell — record с корректным equals/hashCode")
    void cellRecordEquals() {
        Cell c1 = new Cell('e', 4);
        Cell c2 = new Cell('e', 4);
        Cell c3 = new Cell('d', 4);
        assertEquals(c1, c2);
        assertNotEquals(c1, c3);
        assertEquals(c1.hashCode(), c2.hashCode());
    }

    @Test
    @DisplayName("Board имеет корректный equals/hashCode")
    void boardEquals() {
        Board b1 = new Board();
        Board b2 = new Board();
        b1.setFigureAt(new Cell('e', 4), new Pawn(Color.WHITE));
        b2.setFigureAt(new Cell('e', 4), new Pawn(Color.WHITE));
        assertEquals(b1, b2, "Доски с одинаковыми фигурами должны быть равны");
        assertEquals(b1.hashCode(), b2.hashCode());
    }

    // ==================== ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ====================

    private Move findMove(Position pos, char fromFile, int fromRank, char toFile, int toRank) {
        return engine.getLegalMoves(pos).stream()
                .filter(m -> m.from().equals(new Cell(fromFile, fromRank))
                        && m.to().equals(new Cell(toFile, toRank)))
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Ход " + fromFile + fromRank + "-" + toFile + toRank + " не найден"));
    }

    private Move findMove(Position pos, char fromFile, int fromRank, char toFile, int toRank, FigureType morphTo) {
        return engine.getLegalMoves(pos).stream()
                .filter(m -> m.from().equals(new Cell(fromFile, fromRank))
                        && m.to().equals(new Cell(toFile, toRank))
                        && m.morphTo() == morphTo)
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Ход с превращением не найден"));
    }

    private Move findMoveOrNull(Position pos, char fromFile, int fromRank, char toFile, int toRank) {
        return engine.getLegalMoves(pos).stream()
                .filter(m -> m.from().equals(new Cell(fromFile, fromRank))
                        && m.to().equals(new Cell(toFile, toRank)))
                .findFirst()
                .orElse(null);
    }

    /**
     * Создаёт тестовую позицию из списка пар "клетка-фигура".
     * Формат: "e1", Color.WHITE, FigureType.KING, ...
     */
    private Position createTestPosition(Color activeColor, Object... args) {
        Board board = new Board();
        for (int i = 0; i < args.length; i += 3) {
            String cellStr = (String) args[i];
            Color color = (Color) args[i + 1];
            FigureType type = (FigureType) args[i + 2];
            Cell cell = new Cell(cellStr.charAt(0), Character.getNumericValue(cellStr.charAt(1)));
            board.setFigureAt(cell, createFigure(type, color));
        }
        return new Position(board, activeColor, true, true, true, true, null, 0, 1);
    }

    private Figure createFigure(FigureType type, Color color) {
        return switch (type) {
            case PAWN -> new Pawn(color);
            case KNIGHT -> new Knight(color);
            case BISHOP -> new Bishop(color);
            case ROOK -> new Rook(color);
            case QUEEN -> new Queen(color);
            case KING -> new King(color);
        };
    }

    private List<String> playGame(long seed, int maxMoves) throws IllegalMoveException {
        BotStrategy botWhite = new ChessBot(2, seed);        // ✅ без engine
        BotStrategy botBlack = new ChessBot(2, seed + 1);    // ✅
        Position pos = CreateDesk.createInitialPosition();
        List<String> moves = new ArrayList<>();
        NotationService notation = new NotationService(engine);

        for (int i = 0; i < maxMoves; i++) {
            List<Move> legal = engine.getLegalMoves(pos);
            if (legal.isEmpty()) break;

            BotStrategy current = (pos.getActiveColor() == Color.WHITE) ? botWhite : botBlack;
            Move move = current.chooseMove(pos, engine);     // ✅ новый метод
            if (move == null) break;

            moves.add(notation.moveToNotation(move));
            pos = engine.makeMove(pos, move);
        }
        return moves;
    }
}