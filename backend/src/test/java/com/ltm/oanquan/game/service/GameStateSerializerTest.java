package com.ltm.oanquan.game.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ltm.oanquan.engine.GameState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Đảm bảo JSON lưu nước đi giữ các trường bàn cờ mà lịch sử trận cần đọc. */
class GameStateSerializerTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final GameStateSerializer serializer = new GameStateSerializer(objectMapper);

    @Test
    void serializesBoardFieldsUsedByPersistedMoves() throws Exception {
        GameState state = GameState.initial(1);
        state.withDan(1, 2).withScore(0, 3);

        var board = objectMapper.readTree(serializer.serialize(state));

        assertEquals(2, board.get("dan").get(1).asInt());
        assertEquals(true, board.get("quan").get(0).asBoolean());
        assertEquals(3, board.get("scores").get(0).asInt());
        assertEquals(1, board.get("turn").asInt());
        assertEquals(false, board.get("gameOver").asBoolean());
    }
}
