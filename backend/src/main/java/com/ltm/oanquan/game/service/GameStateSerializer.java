/**
 * Chuyển trạng thái nội bộ của engine thành JSON gửi qua mạng và lưu cùng nước đi.
 * Việc chuyển đổi tập trung ở đây giúp giao thức client không phụ thuộc cấu trúc
 * bên trong của {@link com.ltm.oanquan.engine.GameState}.
 */
package com.ltm.oanquan.game.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ltm.oanquan.engine.GameState;

import java.util.List;
import java.util.Map;

/**
 * Chuyển trạng thái engine sang JSON lưu trong {@code match_moves.board_after}.
 * Frontend lịch sử cũng đọc payload này nên tên trường cần ổn định giữa các phiên bản.
 */
public final class GameStateSerializer {

    private final ObjectMapper objectMapper;

    /** Dùng mapper đã cấu hình toàn ứng dụng để JSON được tuần tự hóa thống nhất. */
    public GameStateSerializer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /** Đóng gói số quân từng ô, trạng thái ô quan, điểm, lượt đi và trạng thái kết thúc. */
    public String serialize(GameState state) {
        int[] dan = new int[GameState.PIT_COUNT];
        boolean[] quan = new boolean[GameState.PIT_COUNT];
        for (int pit = 0; pit < GameState.PIT_COUNT; pit++) {
            dan[pit] = state.danAt(pit);
            quan[pit] = state.hasQuan(pit);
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
