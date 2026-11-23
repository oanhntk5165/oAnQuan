/**
 * Đếm thời gian đã trôi qua của ván chơi với bot để hiển thị trên giao diện; bộ đếm
 * được khởi động lại khi sang ván mới và không tiếp tục sau khi trận kết thúc.
 */
import { useEffect, useState } from "react";

// Đếm thời gian trong ván BOT; dừng khi ván kết thúc hoặc bị tạm dừng.
export default function useBotTimer(board, gamePaused) {
  const [botElapsedSeconds, setBotElapsedSeconds] = useState(0);

  useEffect(() => {
    setBotElapsedSeconds(0);
  }, [board.mode, board.matchId]);

  useEffect(() => {
    if (board.mode !== "BOT" || board.gameOver || gamePaused) return undefined;
    const timer = window.setInterval(() => {
      setBotElapsedSeconds((seconds) => seconds + 1);
    }, 1000);
    return () => window.clearInterval(timer);
  }, [board.mode, board.gameOver, gamePaused]);

  return botElapsedSeconds;
}
