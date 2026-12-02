package ru.vsu.cs.oop26.g61.chesses.io;

import ru.vsu.cs.oop26.g61.chesses.Move;
import ru.vsu.cs.oop26.g61.chesses.Position;
import ru.vsu.cs.oop26.g61.chesses.engine.ChessEngine;
import ru.vsu.cs.oop26.g61.chesses.notation.NotationService;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class GameSaver {
    private final NotationService notationService;

    public GameSaver(ChessEngine engine) {
        this.notationService = new NotationService(engine);
    }

    public void saveGame(List<Move> moves, String filePath) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath))) {
            writer.write("{\n  \"game\": \"chess\",\n  \"moves\": [\n");
            for (int i = 0; i < moves.size(); i++) {
                String notation = notationService.moveToNotation(moves.get(i));
                writer.write("    \"" + notation + "\"" + (i < moves.size() - 1 ? "," : "") + "\n");
            }
            writer.write("  ]\n}");
        }
    }

    public List<String> loadGame(String filePath) throws IOException {
        List<String> moves = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("\"") && line.endsWith("\"")) {
                    moves.add(line.substring(1, line.length() - 1).replace(",", ""));
                }
            }
        }
        return moves;
    }
}