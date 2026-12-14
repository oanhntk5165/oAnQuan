/* Xử lý chọn ô và gửi nước đi theo hướng người chơi chọn. */

import { useEffect, useMemo, useState } from "react";

const PLAYER_PITS = {
  0: [1, 2, 3, 4, 5],
  1: [7, 8, 9, 10, 11],
};


export default function useGameInteraction({
  board,
  playerSlot,
  gamePaused,
  isAnimating,
  isTurnNoticeVisible,
  onAction,
}) {
  const [selectedPit, setSelectedPit] = useState(null);
  
  const legalPits = useMemo(() => {
    if (
      !board ||
      (board.mode !== "LOCAL" && gamePaused) ||
      board.gameOver ||
      isAnimating ||
      isTurnNoticeVisible ||
      board.turn !== playerSlot
    ) return [];
    return PLAYER_PITS[playerSlot].filter((pit) => (board.dan?.[pit] ?? 0) > 0);
  }, [board, gamePaused, isAnimating, isTurnNoticeVisible, playerSlot]);

  useEffect(() => {
    if (!board || board.gameOver || board.turn !== playerSlot
      || (selectedPit != null && !legalPits.includes(selectedPit))) {
      setSelectedPit(null);
    }
  }, [board, legalPits, playerSlot, selectedPit]);

  function handlePitSelection(pit) {
    if (
      isAnimating ||
      isTurnNoticeVisible ||
      board.turn !== playerSlot ||
      board.gameOver ||
      !legalPits.includes(pit)
    ) return;
    setSelectedPit(pit);
  }

  
  function sendMove(direction) {
    if (
      isAnimating ||
      isTurnNoticeVisible ||
      selectedPit == null ||
      (board.mode !== "LOCAL" && !legalPits.includes(selectedPit)) ||
      board.turn !== playerSlot
    ) return;
    const pit = selectedPit;
    setSelectedPit(null);
    void onAction("move", { position: pit, direction: pit <= 5 ? -direction : direction });
  }

  return { selectedPit, setSelectedPit, legalPits, handlePitSelection, sendMove };
}
