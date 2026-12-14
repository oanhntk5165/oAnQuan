/* Khai báo cấu hình và các hằng số dùng chung ở Client. */

export const WS_URL = import.meta.env.VITE_WS_URL
  || `${window.location.protocol === "https:" ? "wss:" : "ws:"}//${window.location.hostname}:8080`;
