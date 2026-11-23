/**
 * Tập hợp các hộp thoại hướng dẫn, tạm dừng, xác nhận và kết quả trận. Trạng thái
 * mở/đóng cùng hành động xác nhận đều do component cha truyền xuống để các hộp thoại
 * không tự thay đổi luật chơi hoặc gửi yêu cầu ngoài luồng chung.
 */
import Icon from "../../../shared/components/Icon.jsx";
import MatchResult from "./MatchResult.jsx";

export default function GameDialogs({
  showGuide, closeGuide, botActionPending, showPause, continueGame,
  showGuideFromPause, setShowPause, confirmExit, cancelExitConfirmation,
  exitPending, isSoloGame, board, setConfirmExit, exitMatch, confirmAction,
  setConfirmAction, isAnimating, isTurnNoticeVisible, confirmTurnAction,
  playerSlot, rematchStatus, onExit, onReplay,
}) {
  return (
    <>
      {showGuide && (
        <div
          className="match-dialog-backdrop"
          onMouseDown={(event) => {
            if (event.target === event.currentTarget) void closeGuide();
          }}
        >
          <section
            className="match-dialog ingame-dialog ingame-guide-dialog has-back-button"
            role="dialog"
            aria-modal="true"
            aria-labelledby="match-guide-title"
          >
            <button
              className="card-back-button"
              onClick={() => void closeGuide()}
              disabled={botActionPending}
              aria-label="Quay lại"
              title="Quay lại"
            >
              <Icon name="arrow-left" size={19} />
            </button>
            <h2 id="match-guide-title">Hướng dẫn chơi</h2>
            <p>
              Chọn một ô dân có quân ở hàng của bạn, sau đó bấm ô để đi và chọn hướng rải bạn muốn.
            </p>
            <p>
              Quân được rải lần lượt theo hướng đã chọn. Nếu gặp một ô trống
              và ngay sau đó là ô có quân, người chơi được ăn số quân trong ô đó theo luật Ô ăn quan.
            </p>
            <p>
              Nếu tiếp tục xuất hiện các cặp ô trống – ô có quân hợp lệ, người chơi được ăn liên tiếp.
            </p>
            <p>
              Mỗi quân dân được tính 1 điểm còn quân quan được tính 10 điểm. Khi ván đấu kết thúc,
              người có tổng điểm cao hơn sẽ chiến thắng.
            </p>
            <div className="match-dialog-actions">
              <button
                className="ingame-primary-action"
                onClick={() => void closeGuide()}
                disabled={botActionPending}
              >
                {botActionPending ? "Đang tiếp tục..." : "Tiếp tục chơi"}
              </button>
            </div>
          </section>
        </div>
      )}
      {showPause && (
        <div className="match-dialog-backdrop">
          <section
            className="match-dialog bot-pause-dialog ingame-dialog has-back-button"
            role="dialog"
            aria-modal="true"
            aria-labelledby="bot-pause-title"
          >
            <button
              className="card-back-button"
              onClick={() => void continueGame()}
              disabled={botActionPending}
              aria-label="Quay lại"
              title="Quay lại"
            >
              <Icon name="arrow-left" size={19} />
            </button>
            <h2 id="bot-pause-title">Tạm dừng</h2>
            <button
              className="button button-primary bot-continue-button"
              onClick={() => void continueGame()}
              disabled={botActionPending}
            >
              {botActionPending ? "Đang tiếp tục..." : "Tiếp tục"}
            </button>
            <div className="bot-pause-actions">
              <button onClick={showGuideFromPause} disabled={botActionPending}>
                Hướng dẫn
              </button>
              <button
                className="confirm-surrender"
                onClick={() => {
                  setShowPause(false);
                  setConfirmExit(true);
                }}
                disabled={botActionPending}
              >
                Thoát
              </button>
            </div>
          </section>
        </div>
      )}
      {confirmExit && (
        <div className="match-dialog-backdrop">
          <section
            className="match-dialog ingame-dialog has-back-button"
            role="alertdialog"
            aria-modal="true"
            aria-labelledby="exit-match-title"
          >
            <button
              className="card-back-button"
              onClick={() => void cancelExitConfirmation()}
              disabled={botActionPending || exitPending}
              aria-label="Quay lại"
              title="Quay lại"
            >
              <Icon name="arrow-left" size={19} />
            </button>
            <h2 id="exit-match-title">
              {isSoloGame ? "Xác nhận thoát" : "Thoát ván đấu?"}
            </h2>
            <p>
              {board.mode === "BOT"
                ? "Bạn có chắc muốn thoát ván đấu với máy?"
                : board.mode === "LOCAL"
                  ? "Bạn có chắc muốn thoát ván đấu với bạn? Tỉ số tái đấu trong phiên này sẽ được xoá."
                  : "Thoát lúc này được tính là xin đầu hàng và kết thúc ván."}
            </p>
            <div className="match-dialog-actions">
              {isSoloGame ? (
                <>
                  <button
                    onClick={() => void cancelExitConfirmation()}
                    disabled={botActionPending || exitPending}
                  >
                    Không
                  </button>
                  <button
                    className="confirm-surrender"
                    onClick={() => void exitMatch()}
                    disabled={botActionPending || exitPending}
                  >
                    {exitPending ? "Đang thoát..." : "Có"}
                  </button>
                </>
              ) : (
                <>
                  <button onClick={() => setConfirmExit(false)}>Ở lại</button>
                  <button className="confirm-surrender" onClick={exitMatch}>
                    {board.mode === "LOCAL"
                      ? "Thoát chế độ"
                      : "Đầu hàng và thoát"}
                  </button>
                </>
              )}
            </div>
          </section>
        </div>
      )}
      {confirmAction && (
        <div className="match-dialog-backdrop">
          <section
            className="match-dialog ingame-dialog has-back-button"
            role="alertdialog"
            aria-modal="true"
            aria-labelledby="turn-action-title"
            aria-describedby="turn-action-description"
          >
            <button
              className="card-back-button"
              onClick={() => setConfirmAction("")}
              aria-label="Quay lại"
              title="Quay lại"
            >
              <Icon name="arrow-left" size={19} />
            </button>
            <h2 id="turn-action-title">
              {confirmAction === "pass"
                ? "Xác nhận bỏ lượt?"
                : "Xác nhận đầu hàng?"}
            </h2>
            <p id="turn-action-description">
              {confirmAction === "pass"
                ? "Hệ thống sẽ tự chọn một ô và đi thay bạn. Bỏ lượt hai lần trong ván sẽ bị xử thua."
                : "Đầu hàng sẽ kết thúc ván đấu và tính kết quả thua cho bạn."}
            </p>
            <div className="match-dialog-actions">
              <button onClick={() => setConfirmAction("")}>Quay lại</button>
              <button
                className="confirm-surrender"
                onClick={() => confirmTurnAction(isAnimating, isTurnNoticeVisible)}
              >
                Xác nhận
              </button>
            </div>
          </section>
        </div>
      )}
      {/* Chỉ hiện kết quả sau khi animation nước cuối hoàn tất. */}
      {board.gameOver && !isAnimating && (isSoloGame || board.mode === "RANKED") && (
        <MatchResult
          board={board}
          playerSlot={playerSlot}
          rematchStatus={rematchStatus}
          onExit={onExit}
          onReplay={onReplay}
        />
      )}
    </>
  );
}
