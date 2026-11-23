/**
 * Điều phối tạm dừng và tiếp tục trận bot. Hook ngăn gửi lặp yêu cầu trong lúc một
 * thao tác điều khiển trước đó chưa hoàn tất và trả trạng thái chờ cho giao diện.
 */
import { useCallback, useEffect, useRef, useState } from "react";

// Đồng bộ tạm dừng/tiếp tục với server, khóa thao tác lặp trong khi action đang chờ.
export default function useBotControls(board, onAction) {
  const [botPaused, setBotPaused] = useState(false);
  const [botActionPending, setBotActionPending] = useState(false);
  const lockRef = useRef(false);

// Mỗi ván BOT mới bắt đầu chưa tạm dừng.
  useEffect(() => {
    setBotPaused(false);
  }, [board.mode, board.matchId]);

// Trả true nếu action thành công, false nếu không thể thực hiện.
  const setPauseState = useCallback(async (paused) => {
    if (board.mode !== "BOT" || botPaused === paused) return true;
    if (lockRef.current) return false;
    lockRef.current = true;
    setBotActionPending(true);
    if (paused) setBotPaused(true);
    try {
      const result = await onAction(paused ? "pause_bot" : "resume_bot");
      if (!result) {
        if (paused) setBotPaused(false);
        return false;
      }
      setBotPaused(paused);
      return true;
    } catch (error) {
      if (paused) setBotPaused(false);
      throw error;
    } finally {
      lockRef.current = false;
      setBotActionPending(false);
    }
  }, [board.mode, botPaused, onAction]);

  return {
    botPaused,
    botActionPending,
    pauseBot: () => setPauseState(true),
    resumeBot: () => setPauseState(false),
  };
}
