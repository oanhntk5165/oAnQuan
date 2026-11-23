/**
 * Đại diện cho một kết nối TCP của client. Lớp đọc từng thông điệp theo giao thức,
 * chuyển yêu cầu tới bộ xử lý và gửi phản hồi trở lại đúng kết nối.
 */
package com.ltm.oanquan.server;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Quản lý một socket TCP: đọc từng dòng JSON, chuyển request đến {@link ClientHandler}
 * và ghi mỗi response thành một dòng UTF-8.
 */
final class TcpClientConnection implements Runnable, ClientTransport {

    private final Socket socket;
    private final ClientHandler handler;
    private volatile BufferedWriter writer;

    /** Tạo handler dùng chung với adapter WebSocket cho socket vừa được accept. */
    TcpClientConnection(Socket socket, ObjectMapper json, TcpGameServer server) {
        this.socket = socket;
        this.handler = new ClientHandler(json, server, this);
    }

    /** Đọc request đến khi peer đóng kết nối hoặc handler yêu cầu ngừng xử lý. */
    @Override
    public void run() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                     socket.getInputStream(), StandardCharsets.UTF_8));
             BufferedWriter out = new BufferedWriter(new OutputStreamWriter(
                     socket.getOutputStream(), StandardCharsets.UTF_8))) {
            writer = out;
            String line;
            while ((line = reader.readLine()) != null) {
                // Mỗi dòng TCP chứa trọn một yêu cầu JSON.
                if (!handler.handleMessage(line)) break;
            }
        } catch (IOException e) {
            if (!socket.isClosed()) System.err.println("TCP client error: " + e.getMessage());
        } finally {
            handler.disconnect();
            try {
                socket.close();
            } catch (IOException e) {
                System.err.println("Could not close TCP client: " + e.getMessage());
            }
        }
    }

    /** Socket chỉ được xem là gửi được sau khi writer đã tạo và socket còn mở. */
    @Override
    public boolean isOpen() {
        return writer != null && !socket.isClosed() && socket.isConnected();
    }

    /** Ghi nguyên tử một dòng JSON để response không bị xen kẽ giữa các thread. */
    @Override
    public synchronized void sendText(String message) throws IOException {
        if (!isOpen()) throw new IOException("TCP client is disconnected");
        writer.write(message);
        writer.newLine();
        writer.flush();
    }
}
