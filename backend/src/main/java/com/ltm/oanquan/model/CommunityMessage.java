/**
 * Dữ liệu của một tin nhắn cộng đồng gồm người gửi, nội dung và thời điểm gửi.
 * DAO tạo model này từ bảng {@code community_messages}; service chuyển nó thành payload.
 */
package com.ltm.oanquan.model;

import java.time.Instant;
import java.util.Map;

/** Ánh xạ một hàng của {@code community_messages} thành dữ liệu tin nhắn cộng đồng. */
public record CommunityMessage(
        long id,
        long userId,
        String username,
        String content,
        Instant sentAt
) {
    /** Chuyển model lưu trữ thành payload JSON ổn định mà frontend chat đang sử dụng. */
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
