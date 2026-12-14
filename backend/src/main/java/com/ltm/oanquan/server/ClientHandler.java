/* Tiếp nhận, phân tích JSON, điều hướng yêu cầu và gửi phản hồi cho Client. */

package com.ltm.oanquan.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.ltm.oanquan.common.BusinessException;
import com.ltm.oanquan.dao.DaoException;
import com.ltm.oanquan.model.Users;
import com.ltm.oanquan.ranking.Ranking;

import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

public final class ClientHandler {
    static final int MAX_REQUEST_LENGTH = 16_384;

    private final ObjectMapper json;
    private final TcpGameServer server;
    private final ClientTransport transport;
    private final AtomicBoolean disconnected = new AtomicBoolean();
    private volatile Users currentUser;

    ClientHandler(ObjectMapper json, TcpGameServer server, ClientTransport transport) {
        this.json = json;
        this.server = server;
        this.transport = transport;
        server.registerClient(this);
    }

    synchronized boolean handleMessage(String message) {
        if (message.length() > MAX_REQUEST_LENGTH) {
            sendError("Yêu cầu vượt quá giới hạn kích thước");
            sendError("Yêu cầu vượt quá giới hạn kích thước");
            return false;
        }
        try {
            JsonNode parsed = json.readTree(message);
            if (!(parsed instanceof ObjectNode request)) {
                sendError("Yêu cầu phải là một JSON object");
                sendError("Yêu cầu phải là một JSON object");
                return true;
            }
            String action = request.path("action").asText("");
            Object data = dispatch(action, request);
            send(Map.of("type", "ok", "data", data == null ? Map.of() : data));
        } catch (BusinessException | IllegalArgumentException | IllegalStateException e) {
            sendError(e.getMessage());
        } catch (DaoException e) {
            logDatabaseFailure(e);
            sendError("Không thể hoàn tất yêu cầu do lỗi cơ sở dữ liệu");
            sendError("Không thể hoàn tất yêu cầu do lỗi cơ sở dữ liệu");
        } catch (IOException e) {
            sendError("JSON không hợp lệ");
            sendError("JSON không hợp lệ");
        } catch (RuntimeException e) {
            System.err.println("Client request failed: " + e.getMessage());
            sendError("Lỗi máy chủ");
            sendError("Lỗi máy chủ");
        }
        return true;
    }

    private void logDatabaseFailure(DaoException error) {
        Throwable cause = error.getCause();
        if (cause instanceof SQLException sqlError) {
            System.err.printf("Database request failed: %s (SQLState=%s, errorCode=%d): %s%n",
                    error.getMessage(), sqlError.getSQLState(), sqlError.getErrorCode(),
                    sqlError.getMessage());
        } else if (cause != null) {
            System.err.printf("Database request failed: %s (cause=%s): %s%n",
                    error.getMessage(), cause.getClass().getSimpleName(), cause.getMessage());
        } else {
            System.err.println("Database request failed: " + error.getMessage());
        }
    }

    void disconnect() {
        if (!disconnected.compareAndSet(false, true)) return;
        try {
            server.gameService().handleDisconnect(this);
        } catch (RuntimeException e) {
            System.err.println("Could not process client disconnect: " + e.getMessage());
        } finally {
            server.unregisterClient(this);
        }
    }

    private Object dispatch(String action, ObjectNode request) throws BusinessException {
        return switch (action) {
            case "register" -> register(request);
            case "login" -> login(request);
            case "profile" -> profilePayload(requireFreshUser(request));
            case "leaderboard" -> leaderboard(request);
            case "history" -> matchHistory(request);
            case "match_stats" -> matchStatistics(request);
            case "match_detail" -> matchDetail(request);
            case "list_rooms" -> {
                requireUser(request);
                yield server.gameService().listWaitingRooms();
            }
            case "online_count" -> Map.of("count", server.onlineUserCount());
            case "logout" -> logout();
            case "create_room" -> server.gameService().createRoom(requireFreshUser(request), this);
            case "join_room" -> server.gameService().joinRoom(
                    requireFreshUser(request), this, requireString(request, "code"));
            case "start_room" -> server.gameService().startRoomMatch(
                    requireUser(request), this, requireString(request, "code"));
            case "create_bot" -> server.gameService().createBotMatch(
                    requireUser(request), this, optionalBoolean(request, "goFirst", true));
            case "pause_bot" -> server.gameService().pauseBotMatch(requireUser(request), this);
            case "resume_bot" -> server.gameService().resumeBotMatch(requireUser(request), this);
            case "find_match" -> server.gameService().findMatch(
                    requireFreshUser(request), this);
            case "cancel_matchmaking" -> server.gameService().cancelMatchmaking(requireUser(request));
            case "move" -> server.gameService().playMove(
                    requireUser(request), this,
                    requireInt(request, "position"), requireInt(request, "direction"));
            case "pass" -> server.gameService().passTurn(requireUser(request), this);
            case "resign" -> server.gameService().resign(requireUser(request), this);
            case "rematch" -> server.gameService().requestRematch(requireUser(request), this);
            case "exit_match" -> server.gameService().exitMatch(requireUser(request), this);
            case "community_send" -> server.communityChat().send(
                    requireUser(request), requireString(request, "content"));
            case "community_history" -> {
                requireUser(request);
                long before = request.hasNonNull("before")
                        ? Long.parseLong(request.path("before").asText()) : Long.MAX_VALUE;
                yield server.communityChat().history(before);
            }
            case "state" -> server.gameService().requestMatchState(
                    requireUser(request), this, requireString(request, "code"));
            case "reconnect" -> server.gameService().reconnect(
                    requireUser(request), this, request.path("code").asText(""));
            case "cancel_room" -> server.gameService().cancelRoom(
                    requireUser(request), requireString(request, "code"));
            default -> throw new IllegalArgumentException("Hành động không được hỗ trợ");
            case "state" -> server.gameService().trangThai(
                    nguoiDung(request), this, batBuocChuoi(request, "code"));
            case "reconnect" -> server.gameService().ketNoiLai(
                    nguoiDung(request), this, request.path("code").asText(""));
            case "cancel_room" -> server.gameService().huyPhong(
                    nguoiDung(request), batBuocChuoi(request, "code"));
            default -> throw new IllegalArgumentException("Hành động không được hỗ trợ");
        };
    }

    private Object register(ObjectNode request) throws BusinessException {
        Users user = server.accountService().register(
                requireString(request, "username"), requireString(request, "password"));
        return profilePayload(user);
    /** Tạo tài khoản mới và trả payload hồ sơ công khai sau khi đăng ký thành công. */
    private Object dangKy(ObjectNode request) throws BusinessException {
        Users user = server.taiKhoan().dangKy(
                batBuocChuoi(request, "username"), batBuocChuoi(request, "password"));
        return hoSo(user);
    }

    private Object login(ObjectNode request) throws BusinessException {
        Users user = server.accountService().login(
                requireString(request, "username"), requireString(request, "password"));
    /** Xác thực, tạo session token và trả thông tin hồ sơ cùng token đó. */
    private Object dangNhap(ObjectNode request) throws BusinessException {
        Users user = server.taiKhoan().dangNhap(
                batBuocChuoi(request, "username"), batBuocChuoi(request, "password"));
        currentUser = user;
        String token = server.sessions().create(user);
        Map<String, Object> response = new LinkedHashMap<>(profilePayload(user));
        response.put("token", token);
        return response;
    }

    private Object logout() {
        server.gameService().handleDisconnect(this);
    private Object dangXuat() {
        server.gameService().ngatKetNoi(this);
        currentUser = null;
        return Map.of("status", "SIGNED_OUT");
    }

    private Map<String, Object> profilePayload(Users user) {
        return Map.of("userId", user.getId(), "username", user.getUsername(),
                "points", user.getPoints(), "rating", user.getRating(),
                "level", Ranking.levelForPoints(user.getPoints()),
                "tier", Ranking.tierName(Ranking.tier(user.getPoints())));
    private Map<String, Object> hoSo(Users user) {
        return Map.of("userId", user.getId(), "username", user.getTenDangNhap(),
                "points", user.getDiem(), "rating", user.getRating(),
                "level", Ranking.capDo(user.getDiem()),
                "tier", Ranking.tenBac(Ranking.bac(user.getDiem())));
    }

    private Object leaderboard(ObjectNode request) {
    private Object bangRanking(ObjectNode request) {
        int limit = request.path("limit").asInt(20);
        List<Map<String, Object>> players = server.userDao().getLeaderboard(limit).stream()
                .map(user -> Map.<String, Object>of(
                        "username", user.getUsername(),
                        "points", user.getPoints(),
                        "rating", user.getRating(),
                        "level", Ranking.levelForPoints(user.getPoints()),
                        "tier", Ranking.tierName(Ranking.tier(user.getPoints()))))
                .toList();
        return Map.of("players", players);
    }

    private Object matchHistory(ObjectNode request) throws BusinessException {
        Users user = requireUser(request);
    /** Yêu cầu đăng nhập và trả lịch sử trận đấu của tài khoản hiện tại. */
    private Object lichSu(ObjectNode request) throws BusinessException {
        Users user = nguoiDung(request);
        int limit = request.path("limit").asInt(50);
        return Map.of("matches", server.matchDao().history(user.getId(), limit));
    }

    private Object matchStatistics(ObjectNode request) throws BusinessException {
        Users user = requireUser(request);
        return Map.of("modes", server.matchDao().statistics(user.getId()));
    /** Trả thống kê các trận đã kết thúc của người chơi đã xác thực. */
    private Object thongKe(ObjectNode request) throws BusinessException {
        Users user = nguoiDung(request);
        return Map.of("modes", server.matchDao().thongKe(user.getId()));
    }

    private Object matchDetail(ObjectNode request) throws BusinessException {
        Users user = requireUser(request);
    /** Kiểm tra quyền sở hữu trận trước khi trả chi tiết và danh sách nước đi. */
    private Object chiTiet(ObjectNode request) throws BusinessException {
        Users user = nguoiDung(request);
        long matchId = request.path("matchId").asLong(-1);
        if (matchId < 1) throw new IllegalArgumentException("matchId không hợp lệ");
        Map<String, Object> detail = server.matchDao().getMatchDetail(matchId, user.getId());
        if (detail == null) throw new IllegalArgumentException("Không tìm thấy trận đấu");
        if (matchId < 1) throw new IllegalArgumentException("matchId không hợp lệ");
        Map<String, Object> detail = server.matchDao().chiTiet(matchId, user.getId());
        if (detail == null) throw new IllegalArgumentException("Không tìm thấy trận đấu");
        return detail;
    }

    private Users requireUser(ObjectNode request) throws BusinessException {
    /** Xác thực bằng token request nếu có, nếu không thì dùng tài khoản của kết nối hiện tại. */
    private Users nguoiDung(ObjectNode request) throws BusinessException {
        if (request.hasNonNull("token")) {
            Users user = server.sessions().find(request.path("token").asText());
            if (user == null) throw new BusinessException("Phiên đăng nhập không hợp lệ hoặc đã hết hạn");
            Users user = server.sessions().tim(request.path("token").asText());
            if (user == null) throw new BusinessException("Phiên đăng nhập không hợp lệ hoặc đã hết hạn");
            currentUser = user;
            return user;
        }
        if (currentUser == null) throw new BusinessException("Vui lòng đăng nhập");
        if (currentUser == null) throw new BusinessException("Vui lòng đăng nhập");
        return currentUser;
    }

    private Users requireFreshUser(ObjectNode request) throws BusinessException {
        Users authenticated = requireUser(request);
        Users current = server.userDao().findById(authenticated.getId());
        if (current == null) throw new BusinessException("Tài khoản không còn tồn tại");
    /** Tải lại user từ DB sau xác thực để dùng dữ liệu tài khoản mới nhất. */
    private Users nguoiDungMoi(ObjectNode request) throws BusinessException {
        Users authenticated = nguoiDung(request);
        Users current = server.userDao().timTheoId(authenticated.getId());
        if (current == null) throw new BusinessException("Tài khoản không còn tồn tại");
        return current;
    }

    private String requireString(ObjectNode request, String field) {
    private String batBuocChuoi(ObjectNode request, String field) {
        JsonNode value = request.get(field);
        if (value == null || !value.isTextual() || value.asText().isEmpty()) {
            throw new IllegalArgumentException("Thiếu trường " + field);
            throw new IllegalArgumentException("Thiếu trường " + field);
        }
        return value.asText();
    }

    private int requireInt(ObjectNode request, String field) {
    private int batBuocSoNguyen(ObjectNode request, String field) {
        JsonNode value = request.get(field);
        if (value == null || !value.canConvertToInt()) {
            throw new IllegalArgumentException("Trường " + field + " phải là số nguyên");
            throw new IllegalArgumentException("Trường " + field + " phải là số nguyên");
        }
        return value.asInt();
    }

    private boolean optionalBoolean(ObjectNode request, String field, boolean defaultValue) {
    private boolean tuyChonBoolean(ObjectNode request, String field, boolean defaultValue) {
        JsonNode value = request.get(field);
        if (value == null) return defaultValue;
        if (!value.isBoolean()) {
            throw new IllegalArgumentException("Trường " + field + " phải là boolean");
            throw new IllegalArgumentException("Trường " + field + " phải là boolean");
        }
        return value.booleanValue();
    }

    synchronized void sendEvent(String event, Object data) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("type", "event");
        response.put("event", event);
        response.put("data", data);
        send(response);
    }

    synchronized void sendError(String message) {
        send(Map.of("type", "error", "message", message == null ? "Yêu cầu không hợp lệ" : message));
        send(Map.of("type", "error", "message", message == null ? "Yêu cầu không hợp lệ" : message));
    }

    private synchronized void send(Object message) {
        if (!transport.isOpen()) return;
        try {
            transport.sendText(json.writeValueAsString(message));
        } catch (IOException e) {
            throw new IllegalStateException("Không gửi được dữ liệu tới client", e);
            throw new IllegalStateException("Không gửi được dữ liệu tới client", e);
        }
    }

    Users currentUser() {
        return currentUser;
    }

}
