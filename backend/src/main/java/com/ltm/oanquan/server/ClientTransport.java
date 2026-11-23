/**
 * Giao diện vận chuyển trừu tượng cho việc gửi dữ liệu tới client. Các dịch vụ trận
 * gọi chung giao diện này mà không cần biết kết nối bên dưới là TCP hay WebSocket.
 */
package com.ltm.oanquan.server;

import java.io.IOException;

/** Giao diện gửi dữ liệu tối thiểu để {@link ClientHandler} không phụ thuộc loại transport. */
interface ClientTransport {

    /** Cho biết transport còn có thể gửi dữ liệu hay không. */
    boolean isOpen();

    /** Gửi một frame đã mã hóa; cách đóng khung do TCP/WebSocket đảm nhiệm. */
    void sendText(String message) throws IOException;
}
