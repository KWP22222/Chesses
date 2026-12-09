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

public class GameSaver {
    private final NotationService notation;
    private final ObjectMapper mapper;

    public GameSaver(ChessEngine engine) {
        this.notation = new NotationService(engine);
        this.mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    }

    public void saveGame(List<Move> moves, String filePath) throws IOException {
        saveGame(moves, null, null, filePath);
    }

    public void saveGame(List<Move> moves, String whiteName, String blackName, String filePath) throws IOException {
        GameRecord record = new GameRecord(
                moves.stream().map(notation::moveToNotation).collect(Collectors.toList()),
                whiteName,
                blackName
        );
        mapper.writeValue(new File(filePath), record);
    }

    public GameRecord loadGameRecord(String filePath) throws IOException {
        return mapper.readValue(new File(filePath), GameRecord.class);
    }

    public List<String> loadGame(String filePath) throws IOException {
        return loadGameRecord(filePath).moves;
    }

    public static class GameRecord {
        public List<String> moves;
        public String white;  // стратегия белых (опционально)
        public String black;  //стратегия чёрных (опционально)

        public GameRecord() {}

        public GameRecord(List<String> moves) {
            this.moves = moves;
        }

        public GameRecord(List<String> moves, String white, String black) {
            this.moves = moves;
            this.white = white;
            this.black = black;
        }
    }
}