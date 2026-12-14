/* Chuyển trạng thái bàn chơi thành dữ liệu phục vụ trao đổi với Client. */

package com.ltm.oanquan.game.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ltm.oanquan.engine.GameState;

import java.util.List;
import java.util.Map;


public final class GameStateSerializer {

    private final ObjectMapper objectMapper;

    
    public GameStateSerializer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    
    public String serialize(GameState state) {
        int[] dan = new int[GameState.PIT_COUNT];
        boolean[] quan = new boolean[GameState.PIT_COUNT];
        for (int pit = 0; pit < GameState.PIT_COUNT; pit++) {
            dan[pit] = state.seedsAt(pit);
            quan[pit] = state.hasMandarin(pit);
        }
        Map<String, Object> board = Map.of(
                "dan", dan,
                "quan", quan,
                "scores", List.of(state.score(0), state.score(1)),
                "turn", state.turn(),
                "gameOver", state.isOver()
        );
        try {
            return objectMapper.writeValueAsString(board);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Không thể mã hóa trạng thái bàn cờ", e);
        }
    }
}
