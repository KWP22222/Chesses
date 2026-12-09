package ru.vsu.cs.oop26.g61.chesses;

import ru.vsu.cs.oop26.g61.chesses.bot.*;
import ru.vsu.cs.oop26.g61.chesses.command.CommandInvoker;
import ru.vsu.cs.oop26.g61.chesses.command.MakeMoveCommand;
import ru.vsu.cs.oop26.g61.chesses.engine.ChessEngine;
import ru.vsu.cs.oop26.g61.chesses.engine.GameStateEvaluator;
import ru.vsu.cs.oop26.g61.chesses.exception.IllegalMoveException;
import ru.vsu.cs.oop26.g61.chesses.io.GameSaver;
import ru.vsu.cs.oop26.g61.chesses.notation.NotationService;
import ru.vsu.cs.oop26.g61.chesses.figures.Figure;

import java.io.IOException;
import java.util.List;
import java.util.Scanner;

public class InteractiveGame {
    private final ChessEngine engine;
    private final GameStateEvaluator evaluator;
    private final CommandInvoker invoker;
    private final NotationService notation;
    private final GameSaver saver;
    private final Scanner scanner;

    private Position currentPosition;
    private final Position initialPosition;
    //private int lastUndoCount = 0;

    private BotStrategy whiteStrategy = null;
    private BotStrategy blackStrategy = null;

    public InteractiveGame() {
        this.engine = new ChessEngine();
        this.evaluator = new GameStateEvaluator(engine);
        this.invoker = new CommandInvoker();
        this.notation = new NotationService(engine);
        this.saver = new GameSaver(engine);
        this.scanner = new Scanner(System.in);
        this.initialPosition = CreateDesk.createInitialPosition();
        this.currentPosition = initialPosition;
    }

    public void start() throws IllegalMoveException {
        setupGameMode();
        evaluator.recordPosition(currentPosition);
        printBoard(currentPosition.getBoard());

        while (true) {
            GameStateEvaluator.GameResult result = evaluator.evaluate(currentPosition);
            if (result != GameStateEvaluator.GameResult.ONGOING) {
                printGameResult(result);
                break;
            }

            Color activeColor = currentPosition.getActiveColor();
            BotStrategy currentStrategy = (activeColor == Color.WHITE) ? whiteStrategy : blackStrategy;

            if (currentStrategy == null) {
                handleHumanTurn(activeColor);
            } else {
                handleBotTurn(currentStrategy, activeColor);
            }
        }
    }

    private void setupGameMode() {
        System.out.println("=== НАСТРОЙКА ИГРЫ ===");
        System.out.println("\nВыберите стратегию для БЕЛЫХ:");
        System.out.println("1. Человек");
        System.out.println("2. RandomBot (случайные ходы)");
        System.out.println("3. CapitalistBot (борьба за очки)");
        System.out.println("4. MinimaxBot (минимакс, depth=2)");
        System.out.print("Ваш выбор (1-4): ");

        String whiteChoice = scanner.nextLine().trim();
        whiteStrategy = createStrategy(whiteChoice);

        System.out.println("\nВыберите стратегию для ЧЁРНЫХ:");
        System.out.println("1. Человек");
        System.out.println("2. RandomBot");
        System.out.println("3. CapitalistBot");
        System.out.println("4. MinimaxBot (depth=2)");
        System.out.print("Ваш выбор (1-4): ");

        String blackChoice = scanner.nextLine().trim();
        blackStrategy = createStrategy(blackChoice);

        System.out.println("\n======================");
        System.out.println("Белые: " + (whiteStrategy == null ? "Человек" : whiteStrategy.getName()));
        System.out.println("Чёрные: " + (blackStrategy == null ? "Человек" : blackStrategy.getName()));
        System.out.println("======================\n");
    }

    private BotStrategy createStrategy(String choice) {
        long seed = 42L;
        return switch (choice) {
            case "1" -> null;
            case "2" -> new RandomBot(seed);
            case "3" -> new CapitalistBot(seed);
            case "4" -> new MinimaxBot(2, seed);
            default -> {
                System.out.println("Неверный выбор, используем RandomBot.");
                yield new RandomBot(seed);
            }
        };
    }

    private void handleHumanTurn(Color color) throws IllegalMoveException {
        String sideName = (color == Color.WHITE) ? "БЕЛЫХ" : "ЧЁРНЫХ";
        System.out.print("\nХод " + sideName + " (или команда): ");
        String input = scanner.nextLine().trim().toLowerCase();

        if (input.isEmpty()) return;
        if (handleUserCommand(input)) return;

        try {
            Move move = notation.parseMove(currentPosition, input);
            MakeMoveCommand cmd = new MakeMoveCommand(engine, currentPosition, move);
            invoker.executeCommand(cmd);
            currentPosition = invoker.getCurrentPosition();
            evaluator.recordPosition(currentPosition);
            printBoard(currentPosition.getBoard());
        } catch (Exception e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }

    private void handleBotTurn(BotStrategy strategy, Color color) {

        long start = System.currentTimeMillis();
        Move move = strategy.chooseMove(currentPosition, engine);
        long time = System.currentTimeMillis() - start;

        if (move != null) {
            try {
                MakeMoveCommand cmd = new MakeMoveCommand(engine, currentPosition, move);
                invoker.executeCommand(cmd);
                currentPosition = invoker.getCurrentPosition();
                evaluator.recordPosition(currentPosition);

                System.out.println("🤖 [" + strategy.getName() + "] делает ход: " + notation.moveToNotation(move));
                printBoard(currentPosition.getBoard());
            } catch (Exception e) {
                System.out.println("Бот попытался сделать недопустимый ход: " + e.getMessage());
            }
        }
    }


    /**
     * Обрабатывает специальные команды пользователя.
     * @return true, если команда была распознана и обработана (ход не нужно делать)
     */
    private boolean handleUserCommand(String input){
        if (input.equals("exit") || input.equals("quit")) {
            System.out.println("Игра завершена.");
            System.exit(0);
            return true;
        }

        if (input.equals("undo")) {
            if (!invoker.canUndo()) {
                System.out.println("Нечего отменять — история пуста.");
                return true;
            }
            int count = 0;
            while (invoker.canUndo()) {
                invoker.undo();
                count++;
                Position p = invoker.getCurrentPosition();
                if (p != null && p.getActiveColor() == Color.WHITE) break;
            }
            Position newPos = invoker.getCurrentPosition();
            currentPosition = (newPos != null) ? newPos : initialPosition;
            System.out.println("Отменено ходов: " + count);
            printBoard(currentPosition.getBoard());
            return true;
        }

        if (input.equals("redo")) {
            if (!invoker.canRedo()) {
                System.out.println("Нечего повторять.");
                return true;
            }
            int count = 0;
            try {
                while (invoker.canRedo()) {
                    invoker.redo();
                    count++;
                    Position p = invoker.getCurrentPosition();
                    if (p != null && p.getActiveColor() == Color.WHITE) break;
                }
            } catch (IllegalMoveException e) {
                System.out.println("Ошибка повтора: " + e.getMessage());
                return true;
            }
            Position newPos = invoker.getCurrentPosition();
            currentPosition = (newPos != null) ? newPos : initialPosition;
            System.out.println("Повторено ходов: " + count);
            printBoard(currentPosition.getBoard());
            return true;
        }

        if (input.equals("board")) {
            printBoard(currentPosition.getBoard());
            return true;
        }

        if (input.startsWith("save ")) {
            String filename = input.substring(5).trim();
            if (filename.isEmpty()) {
                System.out.println("Укажите имя файла: save game.json");
                return true;
            }
            try {
                List<Move> history = invoker.getMoveHistory();
                saver.saveGame(history, filename);
                System.out.println("Игра сохранена в " + filename + " (" + history.size() + " ходов)");
            } catch (IOException e) {
                System.out.println("Ошибка сохранения: " + e.getMessage());
            }
            return true;
        }

        if (input.equals("help")) {
            System.out.println("Доступные команды:");
            System.out.println("  e2e4       - сделать ход (формат: откуда-куда)");
            System.out.println("  e7e8q      - ход с превращением пешки в ферзя (q, r, b, n)");
            System.out.println("  undo       - отменить последний ход (ваш и бота)");
            System.out.println("  redo       - повторить отмененный ход");
            System.out.println("  board      - показать текущую доску");
            System.out.println("  save <файл>- сохранить партию в JSON");
            System.out.println("  exit       - выйти из игры");
            return true;
        }

        return false;
    }

    private void printGameResult(GameStateEvaluator.GameResult result) {
        System.out.println("\nИГРА ОКОНЧЕНА");
        switch (result) {
            case CHECKMATE -> {
                Color winner = currentPosition.getActiveColor() == Color.WHITE ? Color.BLACK : Color.WHITE;
                System.out.println("МАТ! Победили " + (winner == Color.WHITE ? "БЕЛЫЕ" : "ЧЕРНЫЕ") + "!");
            }
            case STALEMATE -> System.out.println("ПАТ! Ничья.");
            case DRAW_50_MOVES -> System.out.println("НИЧЬЯ по правилу 50 ходов.");
            case DRAW_REPETITION -> System.out.println(" НИЧЬЯ по троекратному повторению позиции.");
        }
    }

    /**
     * Вывод доски в консоль
     */
    private void printBoard(Board board) {
        System.out.println("  +---+---+---+---+---+---+---+---+");
        for (int num = 8; num >= 1; num--) {
            System.out.print(num + " ");
            for (char sy = 'a'; sy <= 'h'; sy++) {
                Figure figure = board.getFigureAt(new Cell(sy, num));
                String symbol = figure == null ? " " : getFigureSymbol(figure);
                System.out.print("| " + symbol + " ");
            }
            System.out.println("|");
            System.out.println("  +---+---+---+---+---+---+---+---+");
        }
        System.out.println("    a   b   c   d   e   f   g   h");
    }

    private String getFigureSymbol(Figure figure) {
        String piece = switch (figure.getType()) {
            case KING -> "K";
            case QUEEN -> "Q";
            case ROOK -> "R";
            case BISHOP -> "B";
            case KNIGHT -> "N";
            case PAWN -> "P";
        };
        return figure.getColor() == Color.WHITE ? piece : piece.toLowerCase();
    }
}