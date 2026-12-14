/* Định nghĩa cách kiểm tra kết nối và gửi dữ liệu dùng chung cho TCP và WebSocket. */

package com.ltm.oanquan.server;

import java.io.IOException;


interface ClientTransport {

    
    boolean isOpen();

    
    void sendText(String message) throws IOException;
}
