/* Theo dõi thời gian thi đấu khi chơi với máy. */

import { useEffect, useState } from "react";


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
