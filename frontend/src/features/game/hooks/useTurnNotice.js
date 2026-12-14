/* Quản lý thông báo chuyển lượt trên giao diện. */

import { useLayoutEffect, useRef, useState } from "react";


export default function useTurnNotice(board, isAnimating, animationRunning) {
  const [turnNotice, setTurnNotice] = useState(null);
  const timerRef = useRef(null);
  const announcedTurnRef = useRef(null);


  useLayoutEffect(() => {
    if (timerRef.current !== null) {
      window.clearTimeout(timerRef.current);
      timerRef.current = null;
    }
    const supportsTurnNotice = ["BOT", "LOCAL", "RANKED"].includes(board.mode);
    if (!supportsTurnNotice || board.gameOver || isAnimating || animationRunning.current) {
      setTurnNotice(null);
      if (!supportsTurnNotice || board.gameOver) announcedTurnRef.current = null;
      return undefined;
    }

    const turnKey = `${board.matchId ?? board.code}:${board.turn}`;
    if (announcedTurnRef.current === turnKey) return undefined;
    announcedTurnRef.current = turnKey;
    setTurnNotice(board.turn);
    timerRef.current = window.setTimeout(() => {
      setTurnNotice(null);
      timerRef.current = null;
    }, 1000);

    return () => {
      if (timerRef.current !== null) {
        window.clearTimeout(timerRef.current);
        timerRef.current = null;
      }
      if (announcedTurnRef.current === turnKey) announcedTurnRef.current = null;
    };
  }, [board.mode, board.matchId, board.code, board.turn, board.gameOver, isAnimating]);

  return turnNotice;
}
