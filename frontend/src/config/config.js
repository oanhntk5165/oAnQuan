/**
 * Tập trung địa chỉ và cấu hình môi trường mà frontend dùng để kết nối API,
 * WebSocket hoặc các dịch vụ backend khác.
 */
// Cho phép cấu hình endpoint qua biến build; mặc định dùng WebSocket cùng host cổng 8080.
export const WS_URL = import.meta.env.VITE_WS_URL
  || `${window.location.protocol === "https:" ? "wss:" : "ws:"}//${window.location.hostname}:8080`;
