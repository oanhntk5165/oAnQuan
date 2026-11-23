/**
 * Màn hình tổng của một ván: kết hợp các hook điều khiển với phần đầu trận, bàn cờ
 * và hộp thoại. Component xác định vị trí hai người chơi, trạng thái lượt, tạm dừng,
 * bộ đếm giờ và thời điểm cho phép thao tác trong khi hoạt ảnh đang chạy.
 */
import { useState } from "react";
import GameControls from "./GameControls.jsx";
import GameDialogs from "./GameDialogs.jsx";
import GameHeader from "./GameHeader.jsx";
import { MatchBoard } from "./GameBoard.jsx";
import useBotControls from "../hooks/useBotControls.js";
import useBotTimer from "../hooks/useBotTimer.js";
import useGameActions from "../hooks/useGameActions.js";
import useGameAnimation from "../hooks/useGameAnimation.js";
import useGameInteraction from "../hooks/useGameInteraction.js";
import useGameTimer from "../hooks/useGameTimer.js";
import useTurnNotice from "../hooks/useTurnNotice.js";

// Ghép các hook điều khiển trận và giao từng vùng giao diện cho component chuyên trách.
export default function GameScreen({
  auth,
  board,
  onAction,
  onRematch,
  onExitLocal,
  onExitBot,
  onExitRanked,
  rematchStatus = "none",
  muted = false,
  onToggleMute,
  onPlayStoneSound,
}) {
  const [showGuide, setShowGuide] = useState(false);
  const [showPause, setShowPause] = useState(false);
  const playerSlot =
    board.mode === "BOT"
      ? 0
      : board.mode === "LOCAL"
        ? board.turn
        : Math.max(0, board.playerNames?.indexOf(auth.username) ?? 0);
  const opponentSlot = 1 - playerSlot;
  const isSoloGame = board.mode === "BOT" || board.mode === "LOCAL";
  const isOnlineGame = board.mode === "RANKED";
  const usesTopbarLayout = isSoloGame || isOnlineGame;
  const { animationBoard, animationTurn, isAnimating, animationRunning } =
    useGameAnimation(board, onPlayStoneSound);
  const { botPaused, botActionPending, pauseBot, resumeBot } =
    useBotControls(board, onAction);
  const {
    confirmAction, setConfirmAction, confirmExit, setConfirmExit, exitPending,
    surrender, confirmTurnAction, exitMatch,
  } = useGameActions({ board, onAction, onExitLocal });
  const botElapsedSeconds = useBotTimer(board, botPaused);
  const turnNotice = useTurnNotice(board, isAnimating, animationRunning);
  const isTurnNoticeVisible = turnNotice !== null;
  const gamePaused =
    board.mode === "BOT"
      ? botPaused
      : board.mode === "LOCAL"
        ? showGuide || showPause || confirmExit
        : false;
  const localSeconds = useGameTimer({
    board, gamePaused, isAnimating, isTurnNoticeVisible, onAction,
  });
  const { selectedPit, legalPits, handlePitSelection, sendMove } =
    useGameInteraction({
      board, playerSlot, gamePaused, isAnimating, isTurnNoticeVisible, onAction,
    });
  const visualBoard = animationBoard ?? board;
  const topSlot = board.mode === "LOCAL" ? 0 : opponentSlot;
  const bottomSlot = board.mode === "LOCAL" ? 1 : playerSlot;
  const topPits = topSlot === 0 ? [5, 4, 3, 2, 1] : [7, 8, 9, 10, 11];
  const bottomPits = bottomSlot === 0 ? [5, 4, 3, 2, 1] : [7, 8, 9, 10, 11];
  const rightQuanPit = 0;
  const leftQuanPit = 6;
  const visibleTurn =
    isAnimating && animationTurn !== null ? animationTurn : board.turn;
  const gameStatus = board.gameOver
    ? "Ván đấu đã kết thúc"
    : gamePaused
      ? "Ván đấu đang tạm dừng"
      : isAnimating
        ? board.mode === "BOT"
          ? animationTurn === playerSlot
            ? "Bạn đang rải quân..."
            : "Máy đang rải quân..."
          : board.mode === "LOCAL"
            ? `${board.playerNames?.[animationTurn] || `Người chơi ${(animationTurn ?? board.turn) + 1}`} đang rải quân...`
            : `${board.playerNames?.[animationTurn] || "Đối thủ"} đang rải quân...`
        : board.mode === "LOCAL"
          ? `Lượt của ${board.playerNames?.[board.turn] || `Người chơi ${board.turn + 1}`}`
          : board.turn === playerSlot
            ? "Lượt của bạn"
            : board.mode === "BOT"
              ? "Đến lượt máy"
              : "Đối thủ đang đi...";

  async function openGuide() {
    if (!(await pauseBot())) return;
    setShowGuide(true);
  }
  async function closeGuide() {
    if (!(await resumeBot())) return;
    setShowGuide(false);
  }
  async function openPause() {
    if (!(await pauseBot())) return;
    setShowPause(true);
  }
  async function continueGame() {
    if (!(await resumeBot())) return;
    setShowPause(false);
  }
  function showGuideFromPause() {
    setShowPause(false);
    setShowGuide(true);
  }
  async function openExitConfirmation() {
    if (!(await pauseBot())) return;
    setConfirmExit(true);
  }
  async function cancelExitConfirmation() {
    if (!(await resumeBot())) return;
    setConfirmExit(false);
  }

  return (
    <div className={`game-layout ${usesTopbarLayout ? "bot-game-layout" : ""}`}>
      <GameHeader
        auth={auth}
        board={board}
        visualBoard={visualBoard}
        usesTopbarLayout={usesTopbarLayout}
        visibleTurn={visibleTurn}
        topSlot={topSlot}
        bottomSlot={bottomSlot}
        opponentSlot={opponentSlot}
        playerSlot={playerSlot}
        botElapsedSeconds={botElapsedSeconds}
        localSeconds={localSeconds}
        botActionPending={botActionPending}
        exitPending={exitPending}
        openExitConfirmation={openExitConfirmation}
        openGuide={openGuide}
        openPause={openPause}
        surrender={surrender}
        isSoloGame={isSoloGame}
        setShowGuide={setShowGuide}
        setConfirmAction={setConfirmAction}
        setConfirmExit={setConfirmExit}
        isAnimating={isAnimating}
        isTurnNoticeVisible={isTurnNoticeVisible}
        controls={
          <GameControls
            board={board}
            playerSlot={playerSlot}
            surrender={surrender}
            setConfirmAction={setConfirmAction}
            setConfirmExit={setConfirmExit}
            isAnimating={isAnimating}
            isTurnNoticeVisible={isTurnNoticeVisible}
            setShowGuide={setShowGuide}
          />
        }
      />
      <MatchBoard
        board={board}
        visualBoard={visualBoard}
        usesTopbarLayout={usesTopbarLayout}
        rightQuanPit={rightQuanPit}
        leftQuanPit={leftQuanPit}
        topPits={topPits}
        bottomPits={bottomPits}
        selectedPit={selectedPit}
        legalPits={legalPits}
        playerSlot={playerSlot}
        topSlot={topSlot}
        isAnimating={isAnimating}
        isTurnNoticeVisible={isTurnNoticeVisible}
        handlePitSelection={handlePitSelection}
        sendMove={sendMove}
        gameStatus={gameStatus}
        turnNotice={turnNotice}
      />
      <GameDialogs
        showGuide={showGuide}
        closeGuide={closeGuide}
        botActionPending={botActionPending}
        showPause={showPause}
        continueGame={continueGame}
        showGuideFromPause={showGuideFromPause}
        setShowPause={setShowPause}
        confirmExit={confirmExit}
        cancelExitConfirmation={cancelExitConfirmation}
        exitPending={exitPending}
        isSoloGame={isSoloGame}
        board={board}
        setConfirmExit={setConfirmExit}
        exitMatch={exitMatch}
        confirmAction={confirmAction}
        setConfirmAction={setConfirmAction}
        isAnimating={isAnimating}
        isTurnNoticeVisible={isTurnNoticeVisible}
        confirmTurnAction={confirmTurnAction}
        playerSlot={playerSlot}
        rematchStatus={rematchStatus}
        onExit={board.mode === "LOCAL" ? onExitLocal : board.mode === "BOT" ? onExitBot : onExitRanked}
        onReplay={isSoloGame ? onRematch : () => onAction("rematch")}
      />
    </div>
  );
}
