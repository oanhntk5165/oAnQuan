/**
 * Hiển thị phần đầu trận gồm tên người chơi, điểm, đồng hồ và các thao tác nhanh.
 * Dữ liệu bàn cờ được truyền từ GameScreen để phần tiêu đề phản ánh đúng lượt và
 * trạng thái hiện tại của ván.
 */
import Icon from "../../../shared/components/Icon.jsx";
import formatTime from "../../../shared/utils/formatTime.js";

export default function GameHeader({
  auth, board, visualBoard, usesTopbarLayout, visibleTurn, topSlot, bottomSlot,
  opponentSlot, playerSlot, botElapsedSeconds, localSeconds, botActionPending,
  exitPending, openExitConfirmation, openGuide, openPause, surrender, isSoloGame,
  setShowGuide, setConfirmAction, setConfirmExit, isAnimating,
  isTurnNoticeVisible, controls,
}) {
  return (
      <header
        className={`match-topbar ${usesTopbarLayout ? "bot-topbar" : ""}`}
      >
        {usesTopbarLayout ? (
          <>
            <button
              className="bot-top-action"
              onClick={openExitConfirmation}
              disabled={botActionPending || exitPending}
              aria-label="Thoát ván"
              title="Thoát ván"
            >
              <Icon name="arrow-left" size={20} />
            </button>
            <div
              className={`bot-player-card opponent-row ${visibleTurn === topSlot && !board.gameOver ? "is-current-player" : ""}`}
            >
              <span className="match-player-emblem"><Icon name={board.mode === "BOT" ? "monitor" : "user"} /></span>
              <div className="bot-player-info">
                <small>
                  {board.mode === "LOCAL"
                    ? "NGƯỜI CHƠI 1 · HÀNG TRÊN"
                    : board.mode === "BOT"
                      ? "MÁY"
                      : "ĐỐI THỦ"}
                </small>
                <strong>
                  {board.mode === "LOCAL"
                    ? board.playerNames?.[topSlot] || "Người chơi 1"
                    : board.mode === "BOT"
                      ? board.playerNames?.[topSlot] || "Máy"
                      : board.playerNames?.[topSlot] || "Đối thủ"}
                </strong>
              </div>
              <div className="bot-player-score">
                <small>Điểm</small>
                <strong>{visualBoard.scores?.[topSlot] ?? 0}</strong>
              </div>
            </div>
            <div
              className="bot-clock"
              aria-label={`Thời gian chơi ${formatTime((board.mode === "BOT" ? botElapsedSeconds : localSeconds) * 1000)}`}
            >
              <small>Thời gian</small>
              <strong>
                {formatTime(
                  (board.mode === "BOT" ? botElapsedSeconds : localSeconds) *
                  1000,
                )}
              </strong>
            </div>
            <div
              className={`bot-player-card you-row ${visibleTurn === bottomSlot && !board.gameOver ? "is-current-player" : ""}`}
            >
              <span className="match-player-emblem"><Icon name="user" /></span>
              <div className="bot-player-info">
                <small>
                  {board.mode === "LOCAL" ? "NGƯỜI CHƠI 2 · HÀNG DƯỚI" : "BẠN"}
                </small>
                <strong>
                  {board.mode === "LOCAL"
                    ? board.playerNames?.[bottomSlot] || "Người chơi 2"
                    : auth.username}
                </strong>
              </div>
              <div className="bot-player-score">
                <small>Điểm</small>
                <strong>{visualBoard.scores?.[bottomSlot] ?? 0}</strong>
              </div>
            </div>
            <button
              className="bot-top-action bot-help-action"
              onClick={openGuide}
              disabled={botActionPending || exitPending}
              aria-label="Hướng dẫn"
              title="Hướng dẫn"
            >
              <span>?</span>
            </button>
            {isSoloGame ? (
              <button
                className="bot-top-action"
                onClick={openPause}
                disabled={botActionPending || exitPending}
                aria-label="Tạm dừng"
                title="Tạm dừng"
              >
                <Icon name="pause" size={19} />
              </button>
            ) : (
              <button
                className="bot-top-action"
                onClick={surrender}
                disabled={board.gameOver}
                aria-label="Đầu hàng"
                title="Đầu hàng"
              >
                <Icon name="flag" size={19} />
              </button>
            )}
          </>
        ) : (
          <>
            <div className="match-score-strip">
              <div
                className={`match-player-card opponent-row ${visibleTurn === opponentSlot && !board.gameOver ? "is-current-player" : ""}`}
              >
                <div className="player-meta">
                  <strong>
                    {board.playerNames?.[opponentSlot] || "Đối thủ"}
                  </strong>
                  <small>ĐỐI THỦ</small>
                </div>
                <div className="player-score">
                  <small>ĐÁ ĂN ĐƯỢC</small>
                  <strong>{visualBoard.scores?.[opponentSlot] ?? 0}</strong>
                </div>
              </div>
              <div
                className={`match-turn ${board.gameOver ? "" : "is-active"}`}
              >
                <small>
                  {board.gameOver ? "VÁN ĐẤU ĐÃ KẾT THÚC" : "LƯỢT CHƠI"}
                </small>
                <strong>
                  {board.playerNames?.[board.turn] ||
                    (board.turn === playerSlot ? auth.username : "Đối thủ")}
                </strong>
                {!board.gameOver && (
                  <span
                    className={`local-turn-clock ${localSeconds <= 5 ? "clock-warning" : ""}`}
                  >
                    {localSeconds}s
                  </span>
                )}
              </div>
              <div
                className={`match-player-card you-row ${visibleTurn === playerSlot && !board.gameOver ? "is-current-player" : ""}`}
              >
                <div className="player-meta">
                  <strong>
                    {board.mode === "LOCAL"
                      ? board.playerNames?.[playerSlot]
                      : auth.username}
                  </strong>
                  <small>
                    {board.mode === "LOCAL"
                      ? `NGƯỜI CHƠI ${playerSlot + 1}`
                      : "BẠN"}
                  </small>
                </div>
                <div className="player-score">
                  <small>ĐÁ ĂN ĐƯỢC</small>
                  <strong>{visualBoard.scores?.[playerSlot] ?? 0}</strong>
                </div>
              </div>
            </div>
            {controls}
          </>
        )}
      </header>
  );
}
