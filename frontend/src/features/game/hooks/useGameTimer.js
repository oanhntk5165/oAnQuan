/**
 * Theo dõi thời gian còn lại của lượt chơi và báo máy chủ khi hết giờ. Đồng hồ được
 * đồng bộ lại khi lượt thay đổi và dừng trong các trạng thái như tạm dừng hoặc đang
 * phát hoạt ảnh chuyển lượt.
 */
import { useEffect, useRef, useState } from "react";

// Đồng hồ mỗi lượt: lấy ms từ server hoặc 20 giây local, tạm dừng theo UI.
export default function useGameTimer({
  board,
  gamePaused,
  isAnimating,
  isTurnNoticeVisible,
  onAction,
}) {
  const [localSeconds, setLocalSeconds] = useState(20);
  const secondsRef = useRef(20);
  const timeoutSentRef = useRef(false);

  // Khởi tạo lại thời gian khi đổi lượt hoặc bắt đầu ván khác.
  useEffect(() => {
    let remainingSeconds = 20;
    timeoutSentRef.current = false;
    if (board.mode !== "BOT" && !board.gameOver && board.mode !== "LOCAL") {
      remainingSeconds = Math.max(0, Math.ceil((board.remainingMs?.[board.turn] ?? 20_000) / 1000));
    }
    secondsRef.current = remainingSeconds;
    setLocalSeconds(remainingSeconds);
  }, [board.mode, board.turn, board.gameOver, board.matchId]);

  // Interval chỉ chạy khi có thể thao tác; hết giờ LOCAL thì tự thực hiện nước.
  useEffect(() => {
    if (
      board.mode === "BOT" ||
      board.gameOver ||
      gamePaused ||
      isAnimating ||
      isTurnNoticeVisible
    ) return undefined;
    const timer = window.setInterval(() => {
      const nextSeconds = Math.max(0, secondsRef.current - 1);
      secondsRef.current = nextSeconds;
      setLocalSeconds(nextSeconds);

      if (nextSeconds === 0) {
        window.clearInterval(timer);
        if (!timeoutSentRef.current) {
          timeoutSentRef.current = true;
          if (board.mode === "LOCAL") onAction("local_timeout");
        }
      }
    }, 1000);
    return () => window.clearInterval(timer);
  }, [
    board.mode,
    board.turn,
    board.gameOver,
    board.matchId,
    gamePaused,
    isAnimating,
    isTurnNoticeVisible,
    onAction,
  ]);

  return localSeconds;
}
