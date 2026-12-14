/* Biểu diễn dữ liệu một tin nhắn cộng đồng. */

package com.ltm.oanquan.model;

import java.time.Instant;
import java.util.Map;


public record CommunityMessage(
        long id,
        long userId,
        String username,
        String content,
        Instant sentAt
) {
    
    public Map<String, Object> toPayload() {
        return Map.of(
                "id", Long.toString(id),
                "userId", userId,
                "username", username,
                "content", content,
                "sentAt", sentAt.toString()
        );
    }
}
