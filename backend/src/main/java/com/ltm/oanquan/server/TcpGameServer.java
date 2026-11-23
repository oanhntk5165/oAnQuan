/**
 * Khởi chạy máy chủ TCP, chấp nhận kết nối mới và tạo bộ xử lý cho từng client.
 * Lớp cũng cung cấp các dịch vụ dùng chung và đóng tài nguyên khi ứng dụng dừng.
 */
package com.ltm.oanquan.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ltm.oanquan.dao.MatchDao;
import com.ltm.oanquan.dao.CommunityChatDao;
import com.ltm.oanquan.dao.UserDao;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Nơi khởi tạo và kết nối các service, DAO cùng những client đang hoạt động.
 * TCP và WebSocket cùng dùng một instance để chia sẻ tài khoản, trận đấu và phiên đăng nhập.
 */
public final class TcpGameServer implements AutoCloseable {

    private final AccountService taiKhoan = new AccountService();
    private final UserDao userDao = new UserDao();
    private final MatchDao matchDao = new MatchDao();
    private final SessionRegistry sessions = new SessionRegistry();
    private final Set<ClientHandler> activeClients = ConcurrentHashMap.newKeySet();
    private final GameService gameService;
    private final CommunityChatService communityChat = new CommunityChatService(new CommunityChatDao(), message -> {
        for (ClientHandler client : activeClients) {
            if (client.currentUser() == null) continue;
            try { client.sendEvent("community_message", message); }
            catch (RuntimeException ignored) { /* A disconnected recipient must not block others. */ }
        }
    });
    private final AtomicBoolean closed = new AtomicBoolean();

    /** Cấu hình mặc định: 20 giây mỗi lượt và 45 giây chờ reconnect. */
    public TcpGameServer() {
        this(new ObjectMapper(), 20_000, 45_000);
    }

    /** Tạo các service dùng chung với cấu hình thời gian do ứng dụng cung cấp. */
    public TcpGameServer(ObjectMapper json, int timeControlMs, int disconnectGraceMs) {
        this.gameService = new GameService(matchDao, json, timeControlMs, disconnectGraceMs);
    }

    /** Dừng scheduler trận đấu và worker phát chat khi ứng dụng đóng. */
    @Override
    public void close() {
        if (closed.compareAndSet(false, true)) { gameService.close(); communityChat.close(); }
    }

    /** Service đăng ký/đăng nhập dùng bởi handler cùng package. */
    AccountService taiKhoan() { return taiKhoan; }
    /** DAO tài khoản phục vụ xác thực và leaderboard. */
    UserDao userDao() { return userDao; }
    MatchDao matchDao() { return matchDao; }
    /** Registry token đăng nhập. */
    SessionRegistry sessions() { return sessions; }
    /** Điều phối room, lượt chơi, reconnect và kết quả trận. */
    GameService gameService() { return gameService; }
    /** Xử lý chat cộng đồng và lịch sử tin nhắn. */
    CommunityChatService communityChat() { return communityChat; }
    /** Đưa kết nối mới vào tập client để phục vụ đếm online và broadcast. */
    void registerClient(ClientHandler client) { activeClients.add(client); }
    /** Bỏ kết nối đã đóng khỏi tập client đang hoạt động. */
    void unregisterClient(ClientHandler client) { activeClients.remove(client); }

    /** Đếm người dùng đã xác thực duy nhất, không đếm nhiều kết nối của cùng tài khoản. */
    int onlineUserCount() {
        return (int) activeClients.stream()
                .map(ClientHandler::currentUser)
                .filter(java.util.Objects::nonNull)
                .map(user -> user.getId())
                .distinct()
                .count();
    }
}
