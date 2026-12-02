package ru.vsu.cs.oop26.g61.chesses;

import ru.vsu.cs.oop26.g61.chesses.bot.ChessBot;
import ru.vsu.cs.oop26.g61.chesses.command.CommandInvoker;
import ru.vsu.cs.oop26.g61.chesses.command.MakeMoveCommand;
import ru.vsu.cs.oop26.g61.chesses.engine.ChessEngine;
import ru.vsu.cs.oop26.g61.chesses.engine.GameStateEvaluator;
import ru.vsu.cs.oop26.g61.chesses.exception.IllegalMoveException;
import ru.vsu.cs.oop26.g61.chesses.figures.Figure;
import ru.vsu.cs.oop26.g61.chesses.io.GameSaver;
import ru.vsu.cs.oop26.g61.chesses.notation.NotationService;

import java.io.IOException;
import java.util.List;
import java.util.Scanner;

public class InteractiveGame {
    private final ChessEngine engine;
    private final GameStateEvaluator evaluator;
    private final CommandInvoker invoker;
    private final ChessBot bot;
    private final NotationService notation;
    private final GameSaver saver;
    private final Scanner scanner;

    private Position currentPosition;
    private final Position initialPosition;
    private int lastUndoCount = 0;


    public InteractiveGame(String[] args) {
        this.engine = new ChessEngine();
        this.evaluator = new GameStateEvaluator(engine);
        this.invoker = new CommandInvoker();
        long seed = args.length > 0 ? Long.parseLong(args[0]) : 42L;
        this.bot = new ChessBot(engine, 3, seed);
        this.notation = new NotationService(engine);
        this.saver = new GameSaver(engine);
        this.scanner = new Scanner(System.in);

        // Инициализация начальной позиции
        this.initialPosition = CreateDesk.createInitialPosition();
        this.currentPosition = CreateDesk.createInitialPosition();
        this.evaluator.recordPosition(this.currentPosition);
    }

    public void start() throws IllegalMoveException {
        System.out.println("Добро пожаловать в Шахматы");
        System.out.println("Вы играете за БЕЛЫХ. Бот играет за ЧЕРНЫХ.");
        System.out.println("Формат хода: <клетка_откуда><клетка_куда>[превращение опционально] (например: e2e4, e7e8q)");
        System.out.println("Команды: 'undo' (отменить), 'redo' (повторить), 'save <файл>' (сохранить), 'board' (показать доску), 'exit' (выход).\n");

        printBoard(currentPosition.getBoard());

        while (true) {
            // 1. Проверка состояния игры
            GameStateEvaluator.GameResult result = evaluator.evaluate(currentPosition);
            if (result != GameStateEvaluator.GameResult.ONGOING) {
                printGameResult(result);
                break;
            }

            // 2. Ход игрока
            if (currentPosition.getActiveColor() == Color.WHITE) {
                System.out.print("\nВаш ход (или команда): ");
                String input = scanner.nextLine().trim().toLowerCase();

                if (input.isEmpty()) continue;

                if (handleUserCommand(input)) {
                    continue;
                }

                try {
                    Move playerMove = notation.parseMove(currentPosition, input);
                    MakeMoveCommand cmd = new MakeMoveCommand(engine, currentPosition, playerMove);
                    invoker.executeCommand(cmd);
                    currentPosition = invoker.getCurrentPosition();
                    evaluator.recordPosition(currentPosition);

                    System.out.println("Вы сделали ход: " + input);
                    printBoard(currentPosition.getBoard());
                } catch (IllegalArgumentException | IllegalMoveException e) {
                    System.out.println("Ошибка: " + e.getMessage() + ". Попробуйте еще раз.");
                }
            }
            // 3. Ход бота
            else {
                //System.out.println("\nБот думает... (параллельный перебор вариантов)");
                long startTime = System.currentTimeMillis();

                Move botMove = bot.findBestMove(currentPosition);

                long endTime = System.currentTimeMillis();

                if (botMove != null) {
                    MakeMoveCommand cmd = new MakeMoveCommand(engine, currentPosition, botMove);
                    invoker.executeCommand(cmd);
                    currentPosition = invoker.getCurrentPosition();
                    evaluator.recordPosition(currentPosition);

                    String botNotation = notation.moveToNotation(botMove);
                    System.out.println("Бот сделал ход: " + botNotation + " (за " + (endTime - startTime) + " мс)");
                    printBoard(currentPosition.getBoard());
                } else {
                    System.out.println("Бот не может сделать ход.");
                    break;
                }
            }
        }
        scanner.close();
    }

    /**
     * Обрабатывает специальные команды пользователя.
     * @return true, если команда была распознана и обработана (ход не нужно делать)
     */
    private boolean handleUserCommand(String input) throws IllegalMoveException {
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

            int movesToUndo = (currentPosition.getActiveColor() == Color.WHITE) ? 2 : 1;

            for (int i = 0; i < movesToUndo && invoker.canUndo(); i++) {
                invoker.undo();
            }

            Position newPos = invoker.getCurrentPosition();
            currentPosition = (newPos != null) ? newPos : initialPosition;

            System.out.println("Ход отменен. Текущая позиция восстановлена.");
            printBoard(currentPosition.getBoard());
            return true;
        }

        if (input.equals("redo")) {
            if (!invoker.canRedo()) {
                System.out.println("Нечего повторять.");
                return true;
            }

            int movesToRedo = Math.min(lastUndoCount, invoker.getRedoStackSize());
            for (int i = 0; i < movesToRedo; i++) {
                invoker.redo();
            }

            Position newPos = invoker.getCurrentPosition();
            currentPosition = (newPos != null) ? newPos : initialPosition;

            System.out.println("Повторено ходов: " + movesToRedo);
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
     * Простой вывод доски в консоль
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