package ru.vsu.cs.oop26.g61.chesses.io;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import ru.vsu.cs.oop26.g61.chesses.Move;
import ru.vsu.cs.oop26.g61.chesses.engine.ChessEngine;
import ru.vsu.cs.oop26.g61.chesses.notation.NotationService;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Сохранение и загрузка партии в JSON через Jackson.
 */
public class GameSaver {
    private final NotationService notation;
    private final ObjectMapper mapper;

    public GameSaver(ChessEngine engine) {
        this.notation = new NotationService(engine);
        this.mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    }

    public void saveGame(List<Move> moves, String filePath) throws IOException {
        GameRecord record = new GameRecord(
                moves.stream().map(notation::moveToNotation).collect(Collectors.toList())
        );
        mapper.writeValue(new File(filePath), record);
    }

    public List<String> loadGame(String filePath) throws IOException {
        GameRecord record = mapper.readValue(new File(filePath), GameRecord.class);
        return record.moves;
    }

    public static class GameRecord {
        public List<String> moves;
        public GameRecord() {}
        public GameRecord(List<String> moves) { this.moves = moves; }
    }
}