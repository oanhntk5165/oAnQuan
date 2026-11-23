package com.ltm.oanquan.server;

import com.ltm.oanquan.dao.CommunityChatDao;
import com.ltm.oanquan.model.CommunityMessage;
import com.ltm.oanquan.model.Users;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * Kiểm tra giới hạn gửi, lưu tin cộng đồng, phân trang lịch sử và phát broadcast bất đồng bộ.
 * Luồng nền riêng giúp không giữ luồng xử lý yêu cầu khi đang gửi tin tới nhiều kết nối.
 */
final class CommunityChatService implements AutoCloseable {
    private final CommunityChatDao dao;
    private final Consumer<Map<String, Object>> broadcast;
    private final LongSupplier clock;
    private final Map<Long, Long> lastSent = new HashMap<>();
    // Không khóa các ClientHandler khác trong khi đang xử lý yêu cầu gửi của một người.
    private final ExecutorService delivery = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "community-chat-delivery");
        thread.setDaemon(true);
        return thread;
    });

    /** Tạo service với đồng hồ hệ thống; constructor có clock riêng phục vụ test. */
    CommunityChatService(CommunityChatDao dao, Consumer<Map<String, Object>> broadcast) {
        this(dao, broadcast, System::currentTimeMillis);
    }

    /** Constructor cho phép điều khiển thời gian rate-limit trong test. */
    CommunityChatService(CommunityChatDao dao, Consumer<Map<String, Object>> broadcast, LongSupplier clock) {
        this.dao = dao; this.broadcast = broadcast; this.clock = clock;
    }

    /** Kiểm tra quyền/nội dung/rate-limit, lưu trước rồi mới xếp broadcast. */
    synchronized Map<String, Object> send(Users user, String raw) {
        if (user == null) throw new IllegalArgumentException("Vui lòng đăng nhập để gửi tin nhắn.");
        if (raw == null || raw.replace('\u00a0', ' ').isBlank())
            throw new IllegalArgumentException("Tin nhắn không được để trống.");
        if (raw.length() > 500) throw new IllegalArgumentException("Tin nhắn tối đa 500 ký tự.");
        long now = clock.getAsLong();
        lastSent.entrySet().removeIf(entry -> now - entry.getValue() >= 1000);
        if (lastSent.containsKey(user.getId()))
            throw new IllegalArgumentException("Bạn gửi quá nhanh. Vui lòng chờ 1 giây.");
        CommunityMessage savedMessage =
                dao.insert(user.getId(), user.getTenDangNhap(), raw.strip());
        lastSent.put(user.getId(), now);
        Map<String, Object> payload = savedMessage.toPayload();
        delivery.execute(() -> broadcast.accept(payload));
        return payload;
    }

    /** Đọc tối đa 50 tin trước cursor và trả thêm cờ cho biết còn trang cũ hơn. */
    Map<String, Object> history(long before) {
        if (before <= 0) throw new IllegalArgumentException("Mốc lịch sử không hợp lệ.");
        List<CommunityMessage> rows = new ArrayList<>(dao.history(before, 51));
        boolean hasMore = rows.size() > 50;
        if (hasMore) rows.remove(rows.size() - 1);
        Collections.reverse(rows);
        return Map.of("messages", rows.stream().map(CommunityMessage::toPayload).toList(),
                "hasMore", hasMore);
    }

    /** Dừng worker broadcast khi ứng dụng tắt. */
    @Override
    public void close() { delivery.shutdownNow(); }
}
