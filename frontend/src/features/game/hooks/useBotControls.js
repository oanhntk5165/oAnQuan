/* Quản lý thao tác điều khiển và tạm dừng khi chơi với máy. */

import { useCallback, useEffect, useRef, useState } from "react";


export default function useBotControls(board, onAction) {
  const [botPaused, setBotPaused] = useState(false);
  const [botActionPending, setBotActionPending] = useState(false);
  const lockRef = useRef(false);


  useEffect(() => {
    setBotPaused(false);
  }, [board.mode, board.matchId]);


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
