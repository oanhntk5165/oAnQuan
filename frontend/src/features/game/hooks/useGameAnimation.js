/* Điều phối hiệu ứng nước đi và âm thanh trên bàn chơi. */

import { useEffect, useLayoutEffect, useRef, useState } from "react";
import {
  ANIMATION_END_DELAY_MS,
  ANIMATION_STEP_DELAY_MS,
  applyMoveEvent,
  copyBoardForAnimation,
} from "../logic/animationLogic.js";


export default function useGameAnimation(board, onPlayStoneSound) {
  const [animationBoard, setAnimationBoard] = useState(null);
  const [animationTurn, setAnimationTurn] = useState(null);
  const [isAnimating, setIsAnimating] = useState(false);
  const boardRef = useRef(null);
  const queueRef = useRef([]);
  const timerRef = useRef(null);
  const runningRef = useRef(false);
  const soundRef = useRef(onPlayStoneSound);
  soundRef.current = onPlayStoneSound;

  
  useLayoutEffect(() => {
    const previousBoard = boardRef.current;
    boardRef.current = board;
    if (!previousBoard) return;

    const events = Array.isArray(board.moveEvents) ? board.moveEvents : [];
    if (events.length === 0) {
      if (timerRef.current !== null) window.clearTimeout(timerRef.current);
      timerRef.current = null;
      queueRef.current = [];
      runningRef.current = false;
      setAnimationBoard(null);
      setAnimationTurn(null);
      setIsAnimating(false);
      return;
    }

    queueRef.current.push({
      from: copyBoardForAnimation(previousBoard, previousBoard),
      to: copyBoardForAnimation(board, board),
      events,
    });
    if (runningRef.current) return;

    runningRef.current = true;
    setIsAnimating(true);
    const playNext = () => {
      const move = queueRef.current.shift();
      if (!move) {
        runningRef.current = false;
        timerRef.current = null;
        setAnimationBoard(null);
        setAnimationTurn(null);
        setIsAnimating(false);
        return;
      }

      const visual = copyBoardForAnimation(move.from, move.to);
      setAnimationTurn(move.from.turn);
      setAnimationBoard(visual);
      let eventIndex = 0;
      const playStep = () => {
        if (eventIndex >= move.events.length) {
          setAnimationBoard(copyBoardForAnimation(move.to, move.to));
          timerRef.current = window.setTimeout(() => {
            timerRef.current = null;
            playNext();
          }, ANIMATION_END_DELAY_MS);
          return;
        }

        const event = move.events[eventIndex++];
        applyMoveEvent(visual, event, move.from.turn);
        if (event.type === "SOW") soundRef.current?.();
        setAnimationBoard({
          ...visual,
          dan: [...visual.dan],
          quan: [...visual.quan],
          scores: [...visual.scores],
        });
        timerRef.current = window.setTimeout(playStep, ANIMATION_STEP_DELAY_MS);
      };
      playStep();
    };
    playNext();
  }, [board]);


  useEffect(() => () => {
    if (timerRef.current !== null) window.clearTimeout(timerRef.current);
    queueRef.current = [];
    runningRef.current = false;
  }, []);

  return { animationBoard, animationTurn, isAnimating, animationRunning: runningRef };
}
