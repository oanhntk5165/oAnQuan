/* Quản lý thời gian đếm ngược và xử lý khi hết giờ lượt chơi. */

import { useEffect, useRef, useState } from "react";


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

  
  useEffect(() => {
    let remainingSeconds = 20;
    timeoutSentRef.current = false;
    if (board.mode !== "BOT" && !board.gameOver && board.mode !== "LOCAL") {
      remainingSeconds = Math.max(0, Math.ceil((board.remainingMs?.[board.turn] ?? 20_000) / 1000));
    }
    secondsRef.current = remainingSeconds;
    setLocalSeconds(remainingSeconds);
  }, [board.mode, board.turn, board.gameOver, board.matchId]);

  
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
