/**
 * Lưu ánh xạ token phiên tới người chơi đang đăng nhập. ClientHandler và các service
 * tra cứu registry này để xác thực yêu cầu và gắn phiên với kết nối hiện tại.
 */
package com.ltm.oanquan.server;

import com.ltm.oanquan.model.Users;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;

/** Quản lý token đăng nhập ngẫu nhiên có thời hạn, dùng để xác thực request TCP. */
final class SessionRegistry {

    private static final long SESSION_LIFETIME_SECONDS = 12 * 60 * 60;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ConcurrentHashMap<String, Session> sessions = new ConcurrentHashMap<>();

    /** Cấp token không thể đoán trước và gắn với người dùng trong 12 giờ. */
    String tao(Users user) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(token, new Session(user, Instant.now().plusSeconds(SESSION_LIFETIME_SECONDS)));
        return token;
    }

    /** Tra cứu token; token hết hạn được xóa ngay và trả về {@code null}. */
    Users tim(String token) {
        if (token == null)
            return null;
        Session session = sessions.get(token);
        if (session == null)
            return null;
        if (Instant.now().isAfter(session.expiresAt)) {
            sessions.remove(token, session);
            return null;
        }
        return session.user;
    }

    /** Thu hồi token khi đăng xuất; gọi với token null là không có tác dụng. */
    void xoa(String token) {
        if (token != null)
            sessions.remove(token);
    }

    /** Giá trị lưu nội bộ cho mỗi token, gồm chủ sở hữu và thời điểm hết hạn. */
    private record Session(Users user, Instant expiresAt) {
    }
}
