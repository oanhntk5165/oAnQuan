/**
 * Nhận thông điệp từ client, đọc action, kiểm tra trường bắt buộc rồi gọi service
 * tương ứng. Kết quả hoặc lỗi được đóng gói theo giao thức chung để trả qua TCP hay
 * WebSocket.
 */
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

/**
 * Bá»™ Ä‘iá»u há»£p giao thá»©c dÃ¹ng chung cho TCP vÃ  WebSocket: xÃ¡c thá»±c/kiá»ƒm tra request JSON,
 * gá»i service tÆ°Æ¡ng á»©ng vÃ  chuáº©n hÃ³a response hoáº·c lá»—i tráº£ vá» client.
 */
public final class ClientHandler {

    /** Limit a single JSON message so clients cannot submit oversized requests. */
    static final int MAX_REQUEST_LENGTH = 16_384;

    private final ObjectMapper json;
    private final TcpGameServer server;
    private final ClientTransport transport;
    private final AtomicBoolean disconnected = new AtomicBoolean();
    private volatile Users currentUser;

    /** Gáº¯n transport vá»›i cÃ¡c service dÃ¹ng chung; Ä‘Äƒng kÃ½ káº¿t ná»‘i Ä‘á»ƒ Ä‘áº¿m ngÆ°á»i online. */
    ClientHandler(ObjectMapper json, TcpGameServer server, ClientTransport transport) {
        this.json = json;
        this.server = server;
        this.transport = transport;
        server.registerClient(this);
    }

    /** Xử lý một thông điệp JSON hoàn chỉnh; trả false nếu thông điệp vượt giới hạn kích thước. */
    synchronized boolean handleMessage(String message) {
        if (message.length() > MAX_REQUEST_LENGTH) {
            sendError("YÃªu cáº§u vÆ°á»£t quÃ¡ giá»›i háº¡n kÃ­ch thÆ°á»›c");
            return false;
        }
        try {
            JsonNode parsed = json.readTree(message);
            if (!(parsed instanceof ObjectNode request)) {
                sendError("YÃªu cáº§u pháº£i lÃ  má»™t JSON object");
                return true;
            }
            String action = request.path("action").asText("");
            Object data = dispatch(action, request);
            send(Map.of("type", "ok", "data", data == null ? Map.of() : data));
        } catch (BusinessException | IllegalArgumentException | IllegalStateException e) {
            sendError(e.getMessage());
        } catch (DaoException e) {
            logDatabaseFailure(e);
            sendError("KhÃ´ng thá»ƒ hoÃ n táº¥t yÃªu cáº§u do lá»—i cÆ¡ sá»Ÿ dá»¯ liá»‡u");
        } catch (IOException e) {
            sendError("JSON khÃ´ng há»£p lá»‡");
        } catch (RuntimeException e) {
            System.err.println("Client request failed: " + e.getMessage());
            sendError("Lá»—i mÃ¡y chá»§");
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
            server.gameService().ngatKetNoi(this);
        } catch (RuntimeException e) {
            System.err.println("Could not process client disconnect: " + e.getMessage());
        } finally {
            server.unregisterClient(this);
        }
    }

    /** Äá»‹nh tuyáº¿n má»™t action JSON vÃ  chuyá»ƒn lá»—i nghiá»‡p vá»¥/háº¡ táº§ng thÃ nh response chuáº©n. */
    private Object dispatch(String action, ObjectNode request) throws BusinessException {
        return switch (action) {
            case "register" -> dangKy(request);
            case "login" -> dangNhap(request);
            case "profile" -> hoSo(nguoiDungMoi(request));
            case "leaderboard" -> bangRanking(request);
            case "history" -> lichSu(request);
            case "match_stats" -> thongKe(request);
            case "match_detail" -> chiTiet(request);
            case "list_rooms" -> {
                nguoiDung(request);
                yield server.gameService().phongDangCho();
            }
            case "online_count" -> Map.of("count", server.onlineUserCount());
            case "logout" -> dangXuat();
            case "create_room" -> server.gameService().taoPhong(nguoiDungMoi(request), this);
            case "join_room" -> server.gameService().thamGiaPhong(
                    nguoiDungMoi(request), this, batBuocChuoi(request, "code"));
            case "start_room" -> server.gameService().batDauPhong(
                    nguoiDung(request), this, batBuocChuoi(request, "code"));
            case "create_bot" -> server.gameService().taoTranBot(
                    nguoiDung(request), this, tuyChonBoolean(request, "goFirst", true));
            case "pause_bot" -> server.gameService().tamDungTranBot(nguoiDung(request), this);
            case "resume_bot" -> server.gameService().tiepTucTranBot(nguoiDung(request), this);
            case "find_match" -> server.gameService().timTran(
                    nguoiDungMoi(request), this);
            case "cancel_matchmaking" -> server.gameService().huyTimTran(nguoiDung(request));
            case "move" -> server.gameService().diChuyen(
                    nguoiDung(request), this,
                    batBuocSoNguyen(request, "position"), batBuocSoNguyen(request, "direction"));
            case "pass" -> server.gameService().boLuot(nguoiDung(request), this);
            case "resign" -> server.gameService().dauHang(nguoiDung(request), this);
            case "rematch" -> server.gameService().taiDau(nguoiDung(request), this);
            case "exit_match" -> server.gameService().thoatTran(nguoiDung(request), this);
            case "community_send" -> server.communityChat().send(
                    nguoiDung(request), batBuocChuoi(request, "content"));
            case "community_history" -> {
                nguoiDung(request);
                long before = request.hasNonNull("before")
                        ? Long.parseLong(request.path("before").asText()) : Long.MAX_VALUE;
                yield server.communityChat().history(before);
            }
            case "state" -> server.gameService().trangThai(
                    nguoiDung(request), this, batBuocChuoi(request, "code"));
            case "reconnect" -> server.gameService().ketNoiLai(
                    nguoiDung(request), this, request.path("code").asText(""));
            case "cancel_room" -> server.gameService().huyPhong(
                    nguoiDung(request), batBuocChuoi(request, "code"));
            default -> throw new IllegalArgumentException("HÃ nh Ä‘á»™ng khÃ´ng Ä‘Æ°á»£c há»— trá»£");
        };
    }

    /** Táº¡o tÃ i khoáº£n má»›i vÃ  tráº£ payload há»“ sÆ¡ cÃ´ng khai sau khi Ä‘Äƒng kÃ½ thÃ nh cÃ´ng. */
    private Object dangKy(ObjectNode request) throws BusinessException {
        Users user = server.taiKhoan().dangKy(
                batBuocChuoi(request, "username"), batBuocChuoi(request, "password"));
        return hoSo(user);
    }

    /** XÃ¡c thá»±c, táº¡o session token vÃ  tráº£ thÃ´ng tin há»“ sÆ¡ cÃ¹ng token Ä‘Ã³. */
    private Object dangNhap(ObjectNode request) throws BusinessException {
        Users user = server.taiKhoan().dangNhap(
                batBuocChuoi(request, "username"), batBuocChuoi(request, "password"));
        currentUser = user;
        String token = server.sessions().tao(user);
        Map<String, Object> response = new LinkedHashMap<>(hoSo(user));
        response.put("token", token);
        return response;
    }

    /** Thu há»“i tráº¡ng thÃ¡i káº¿t ná»‘i tráº­n vÃ  xÃ³a xÃ¡c thá»±c cá»¥c bá»™ cá»§a client. */
    private Object dangXuat() {
        server.gameService().ngatKetNoi(this);
        currentUser = null;
        return Map.of("status", "SIGNED_OUT");
    }

    /** Chá»‰ xuáº¥t cÃ¡c trÆ°á»ng há»“ sÆ¡ an toÃ n; khÃ´ng gá»­i hash máº­t kháº©u Ä‘áº¿n client. */
    private Map<String, Object> hoSo(Users user) {
        return Map.of("userId", user.getId(), "username", user.getTenDangNhap(),
                "points", user.getDiem(), "rating", user.getRating(),
                "level", Ranking.capDo(user.getDiem()),
                "tier", Ranking.tenBac(Ranking.bac(user.getDiem())));
    }

    /** Äá»c leaderboard vÃ  bá»• sung cáº¥p/báº­c suy ra tá»« Ä‘iá»ƒm hiá»‡n táº¡i. */
    private Object bangRanking(ObjectNode request) {
        int limit = request.path("limit").asInt(20);
        List<Map<String, Object>> players = server.userDao().bangRanking(limit).stream()
                .map(user -> Map.<String, Object>of(
                        "username", user.getTenDangNhap(),
                        "points", user.getDiem(),
                        "rating", user.getRating(),
                        "level", Ranking.capDo(user.getDiem()),
                        "tier", Ranking.tenBac(Ranking.bac(user.getDiem()))))
                .toList();
        return Map.of("players", players);
    }

    /** YÃªu cáº§u Ä‘Äƒng nháº­p vÃ  tráº£ lá»‹ch sá»­ tráº­n cá»§a tÃ i khoáº£n hiá»‡n táº¡i. */
    private Object lichSu(ObjectNode request) throws BusinessException {
        Users user = nguoiDung(request);
        int limit = request.path("limit").asInt(50);
        return Map.of("matches", server.matchDao().lichSu(user.getId(), limit));
    }

    /** Tráº£ thá»‘ng kÃª cÃ¡c tráº­n Ä‘Ã£ káº¿t thÃºc cá»§a ngÆ°á»i chÆ¡i Ä‘Ã£ xÃ¡c thá»±c. */
    private Object thongKe(ObjectNode request) throws BusinessException {
        Users user = nguoiDung(request);
        return Map.of("modes", server.matchDao().thongKe(user.getId()));
    }

    /** Kiá»ƒm tra quyá»n sá»Ÿ há»¯u tráº­n trÆ°á»›c khi tráº£ chi tiáº¿t vÃ  danh sÃ¡ch nÆ°á»›c Ä‘i. */
    private Object chiTiet(ObjectNode request) throws BusinessException {
        Users user = nguoiDung(request);
        long matchId = request.path("matchId").asLong(-1);
        if (matchId < 1) throw new IllegalArgumentException("matchId khÃ´ng há»£p lá»‡");
        Map<String, Object> detail = server.matchDao().chiTiet(matchId, user.getId());
        if (detail == null) throw new IllegalArgumentException("KhÃ´ng tÃ¬m tháº¥y tráº­n Ä‘áº¥u");
        return detail;
    }

    /** XÃ¡c thá»±c báº±ng token request náº¿u cÃ³, náº¿u khÃ´ng dÃ¹ng tÃ i khoáº£n cá»§a káº¿t ná»‘i hiá»‡n táº¡i. */
    private Users nguoiDung(ObjectNode request) throws BusinessException {
        if (request.hasNonNull("token")) {
            Users user = server.sessions().tim(request.path("token").asText());
            if (user == null) throw new BusinessException("PhiÃªn Ä‘Äƒng nháº­p khÃ´ng há»£p lá»‡ hoáº·c Ä‘Ã£ háº¿t háº¡n");
            currentUser = user;
            return user;
        }
        if (currentUser == null) throw new BusinessException("Vui lÃ²ng Ä‘Äƒng nháº­p");
        return currentUser;
    }

    /** Táº£i láº¡i user tá»« DB sau xÃ¡c thá»±c Ä‘á»ƒ dÃ¹ng dá»¯ liá»‡u tÃ i khoáº£n má»›i nháº¥t. */
    private Users nguoiDungMoi(ObjectNode request) throws BusinessException {
        Users authenticated = nguoiDung(request);
        Users current = server.userDao().timTheoId(authenticated.getId());
        if (current == null) throw new BusinessException("TÃ i khoáº£n khÃ´ng cÃ²n tá»“n táº¡i");
        return current;
    }

    /** Äá»c trÆ°á»ng báº¯t buá»™c vÃ  tá»« chá»‘i giÃ¡ trá»‹ thiáº¿u, null, sai kiá»ƒu hoáº·c rá»—ng. */
    private String batBuocChuoi(ObjectNode request, String field) {
        JsonNode value = request.get(field);
        if (value == null || !value.isTextual() || value.asText().isEmpty()) {
            throw new IllegalArgumentException("Thiáº¿u trÆ°á»ng " + field);
        }
        return value.asText();
    }

    /** Äá»c trÆ°á»ng sá»‘ nguyÃªn báº¯t buá»™c, khÃ´ng Ã©p kiá»ƒu tá»« giÃ¡ trá»‹ JSON khÃ¡c. */
    private int batBuocSoNguyen(ObjectNode request, String field) {
        JsonNode value = request.get(field);
        if (value == null || !value.canConvertToInt()) {
            throw new IllegalArgumentException("TrÆ°á»ng " + field + " pháº£i lÃ  sá»‘ nguyÃªn");
        }
        return value.asInt();
    }

    /** Äá»c boolean tÃ¹y chá»n; dÃ¹ng giÃ¡ trá»‹ máº·c Ä‘á»‹nh náº¿u trÆ°á»ng khÃ´ng Ä‘Æ°á»£c gá»­i. */
    private boolean tuyChonBoolean(ObjectNode request, String field, boolean defaultValue) {
        JsonNode value = request.get(field);
        if (value == null) return defaultValue;
        if (!value.isBoolean()) {
            throw new IllegalArgumentException("TrÆ°á»ng " + field + " pháº£i lÃ  boolean");
        }
        return value.booleanValue();
    }

    /** Gá»­i event server-push theo envelope chuáº©n cá»§a giao thá»©c. */
    synchronized void sendEvent(String event, Object data) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("type", "event");
        response.put("event", event);
        response.put("data", data);
        send(response);
    }

    /** Gá»­i lá»—i theo envelope chuáº©n, thay thÃ´ng bÃ¡o null báº±ng ná»™i dung máº·c Ä‘á»‹nh. */
    synchronized void sendError(String message) {
        send(Map.of("type", "error", "message", message == null ? "YÃªu cáº§u khÃ´ng há»£p lá»‡" : message));
    }

    /** MÃ£ hÃ³a payload JSON rá»“i gá»­i qua transport hiá»‡n táº¡i. */
    private synchronized void send(Object message) {
        if (!transport.isOpen()) return;
        try {
            transport.sendText(json.writeValueAsString(message));
        } catch (IOException e) {
            throw new IllegalStateException("KhÃ´ng gá»­i Ä‘Æ°á»£c dá»¯ liá»‡u tá»›i client", e);
        }
    }

    /** NgÆ°á»i dÃ¹ng Ä‘Ã£ xÃ¡c thá»±c trÃªn káº¿t ná»‘i nÃ y, hoáº·c null náº¿u chÆ°a Ä‘Äƒng nháº­p. */
    Users currentUser() {
        return currentUser;
    }

}
