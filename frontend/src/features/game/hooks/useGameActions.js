/**
 * Gom các thao tác cấp trận như đầu hàng, xác nhận hành động và thoát trận. Hook
 * kiểm tra trạng thái đang chờ rồi gọi callback mà GameScreen cung cấp, giúp các nút
 * và hộp thoại dùng chung một luồng xử lý.
 */
import { useRef, useState } from "react";

// Gom xác nhận bỏ lượt/đầu hàng/thoát để component nối với giao diện.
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

// LOCAL thoát tại chỗ; BOT và online gửi action kết thúc trận lên server.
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
