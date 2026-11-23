/**
 * Đổi số giây thành chuỗi thời gian ngắn để hiển thị trên đồng hồ trận và phần
 * thống kê. Hàm không thay đổi dữ liệu đầu vào.
 */
// chuyển thời gian từ mili giây sang phút
export default function formatTime(milliseconds) {
  const totalSeconds = Math.max(0, Math.floor((milliseconds || 0) / 1000));
  return `${String(Math.floor(totalSeconds / 60)).padStart(2, "0")}:${String(totalSeconds % 60).padStart(2, "0")}`;
}
