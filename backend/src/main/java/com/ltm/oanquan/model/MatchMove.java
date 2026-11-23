package com.ltm.oanquan.model;

import java.util.LinkedHashMap;
import java.util.Map;

/** Ánh xạ một hàng của {@code match_moves}, gồm nước đi và trạng thái bàn sau nước đó. */
public record MatchMove(
        long matchId,
        int moveNo,
        int playerSlot,
        String action,
        Integer startPit,
        Integer direction,
        int gained,
        int timeSpentMs,
        String boardAfter
) {
    /** Đổi tên trường database sang cấu trúc payload mà màn hình chi tiết trận đang dùng. */
    public Map<String, Object> toPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("moveNo", moveNo);
        payload.put("playerSlot", playerSlot);
        payload.put("action", action);
        payload.put("position", startPit);
        payload.put("direction", direction);
        payload.put("gained", gained);
        payload.put("timeSpentMs", timeSpentMs);
        payload.put("board", boardAfter);
        return payload;
    }
}
