/**
 * Cầu nối giữa WebSocket của Spring và bộ xử lý giao thức dùng chung. Lớp chuyển
 * thông điệp nhận được tới ClientHandler và dọn phiên ứng dụng khi socket đóng.
 */
package com.ltm.oanquan.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Adapter Spring WebSocket: mỗi session có một {@link ClientHandler} dùng chung
 * với TCP để xác thực và xử lý cùng giao thức JSON.
 */
@Component
final class SpringWebSocketHandler extends TextWebSocketHandler {

    private final ObjectMapper json;
    private final TcpGameServer application;
    private final ConcurrentHashMap<String, ClientHandler> clients = new ConcurrentHashMap<>();

    /** Nhận mapper và server dùng chung để tạo handler cho từng kết nối mới. */
    SpringWebSocketHandler(ObjectMapper json, TcpGameServer application) {
        this.json = json;
        this.application = application;
    }

    /** Tạo transport an toàn và gắn client handler vào WebSocket session. */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        WebSocketSession safeSession = new ConcurrentWebSocketSessionDecorator(
                session, 10_000, ClientHandler.MAX_REQUEST_LENGTH * 4);
        ClientTransport transport = new ClientTransport() {
            @Override
            public boolean isOpen() {
                return safeSession.isOpen();
            }

            @Override
            public void sendText(String message) throws IOException {
                if (!safeSession.isOpen()) throw new IOException("WebSocket client is disconnected");
                safeSession.sendMessage(new TextMessage(message));
            }
        };
        clients.put(session.getId(), new ClientHandler(json, application, transport));
    }

    /** Chuyển mỗi text frame JSON đến handler; đóng kết nối nếu request vượt giới hạn. */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        ClientHandler client = clients.get(session.getId());
        if (client != null && !client.handleMessage(message.getPayload())) {
            session.close(CloseStatus.TOO_BIG_TO_PROCESS);
        }
    }

    /** Từ chối binary frame vì giao thức ứng dụng chỉ nhận JSON dạng text. */
    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) {
        try {
            session.close(CloseStatus.NOT_ACCEPTABLE.withReason("Only text JSON messages are supported"));
        } catch (IOException e) {
            System.err.println("Could not close WebSocket client after binary message: " + e.getMessage());
        }
    }

    /** Dọn handler sau khi peer đóng session và cập nhật trạng thái trận đấu. */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        disconnect(session);
    }

    /** Thông báo lỗi transport cho game service rồi đóng session nếu vẫn còn mở. */
    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws IOException {
        disconnect(session);
        if (session.isOpen()) session.close(CloseStatus.SERVER_ERROR);
    }

    /** Dọn client handler và báo game service xử lý trạng thái mất kết nối. */
    private void disconnect(WebSocketSession session) {
        ClientHandler client = clients.remove(session.getId());
        if (client != null) client.disconnect();
    }
}
