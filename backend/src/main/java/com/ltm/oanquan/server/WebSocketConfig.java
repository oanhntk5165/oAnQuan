/**
 * Đăng ký endpoint WebSocket và các quy tắc kết nối cần thiết để frontend mở socket
 * tới backend.
 */
package com.ltm.oanquan.server;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.standard.ServletServerContainerFactoryBean;

/** Đăng ký WebSocket endpoint gốc và giới hạn frame để phù hợp giới hạn request của handler. */
@Configuration
@EnableWebSocket
class WebSocketConfig implements WebSocketConfigurer {

    private final SpringWebSocketHandler handler;
    private final String[] allowedOrigins;

    /** Nạp danh sách origin cho phép từ cấu hình, phân tách bằng dấu phẩy. */
    WebSocketConfig(SpringWebSocketHandler handler,
            @Value("${oanquan.allowed-origins:*}") String allowedOrigins) {
        this.handler = handler;
        this.allowedOrigins = allowedOrigins.split("\\s*,\\s*");
    }

    /** Dùng chung endpoint cho các client WebSocket và áp dụng allowlist origin. */
    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/").setAllowedOriginPatterns(allowedOrigins);
    }

    /** Giới hạn buffer ở cùng mức kiểm tra kích thước của {@link ClientHandler}. */
    @Bean
    ServletServerContainerFactoryBean webSocketContainer() {
        ServletServerContainerFactoryBean container = new ServletServerContainerFactoryBean();
        container.setMaxTextMessageBufferSize(ClientHandler.MAX_REQUEST_LENGTH);
        container.setMaxBinaryMessageBufferSize(ClientHandler.MAX_REQUEST_LENGTH);
        return container;
    }
}
