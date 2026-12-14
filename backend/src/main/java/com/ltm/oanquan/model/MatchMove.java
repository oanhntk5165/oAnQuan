/* Biểu diễn dữ liệu nước đi được lưu trong lịch sử trận đấu. */

package com.ltm.oanquan.model;

import java.util.LinkedHashMap;
import java.util.Map;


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
