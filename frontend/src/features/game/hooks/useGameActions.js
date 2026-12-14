/* Xử lý các thao tác bỏ lượt, đầu hàng và thoát trận. */

import { useRef, useState } from "react";


export default function useGameActions({ board, onAction, onExitLocal }) {
  const [confirmAction, setConfirmAction] = useState("");
  const [confirmExit, setConfirmExit] = useState(false);
  const [exitPending, setExitPending] = useState(false);
  const exitLockRef = useRef(false);

  function surrender() {
    setConfirmAction("resign");
  }

  function confirmTurnAction(isAnimating, isTurnNoticeVisible) {
    const action = confirmAction;
    setConfirmAction("");
    if (action && !isAnimating && !isTurnNoticeVisible) void onAction(action);
  }


  async function exitMatch() {
    setConfirmExit(false);
    if (board.mode === "LOCAL") {
      onExitLocal?.();
      return;
    }
    if (board.mode !== "BOT") {
      void onAction("resign");
      return;
    }
    if (exitLockRef.current) return;
    exitLockRef.current = true;
    setExitPending(true);
    try {
      const result = await onAction("resign");
      if (!result) setConfirmExit(true);
    } catch (error) {
      setConfirmExit(true);
      throw error;
    } finally {
      exitLockRef.current = false;
      setExitPending(false);
    }
  }

  return {
    confirmAction,
    setConfirmAction,
    confirmExit,
    setConfirmExit,
    exitPending,
    surrender,
    confirmTurnAction,
    exitMatch,
  };
}
