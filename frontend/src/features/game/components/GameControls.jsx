/**
 * Hiển thị các nút thao tác trong trận như hướng dẫn, đầu hàng hoặc thoát trận.
 * Component chỉ trình bày và gọi callback được truyền vào; kiểm tra điều kiện và
 * gửi lệnh được giữ ở lớp điều phối trận.
 */
import Icon from "../../../shared/components/Icon.jsx";

export default function GameControls({
  board, playerSlot, surrender, setConfirmAction, setConfirmExit,
  isAnimating, isTurnNoticeVisible,
  setShowGuide,
}) {
  return (
            <nav className="match-actions" aria-label="Thao tác ván đấu">
              <button
                onClick={() => setShowGuide(true)}
                aria-label="Hướng dẫn"
                title="Hướng dẫn"
              >
                <Icon name="book" size={19} />
                <span>Hướng dẫn</span>
              </button>
              {board.mode !== "LOCAL" && (
                <button
                  onClick={surrender}
                  disabled={isAnimating || board.gameOver}
                  aria-label="Xin đầu hàng"
                  title="Xin đầu hàng"
                >
                  <Icon name="flag" size={19} />
                  <span>Đầu hàng</span>
                </button>
              )}
              {board.mode !== "LOCAL" &&
                board.turn === playerSlot &&
                !board.gameOver && (
                  <button
                    onClick={() => setConfirmAction("pass")}
                    disabled={isAnimating || isTurnNoticeVisible}
                    aria-label="Bỏ lượt"
                    title="Bỏ lượt, hệ thống tự đi một ô"
                  >
                    <Icon name="refresh" size={19} />
                    <span>Bỏ lượt</span>
                  </button>
                )}
              {board.mode === "LOCAL" && !board.gameOver && (
                <button
                  onClick={() => setConfirmAction("pass")}
                  disabled={isAnimating || isTurnNoticeVisible}
                  aria-label="Bỏ lượt"
                  title="Mỗi người bỏ lượt hai lần sẽ thua"
                >
                  <Icon name="refresh" size={19} />
                  <span>Bỏ lượt</span>
                </button>
              )}
              <button
                onClick={() => setConfirmExit(true)}
                aria-label="Thoát ván"
                title="Thoát ván"
              >
                <Icon name="logout" size={19} />
                <span>Thoát</span>
              </button>
            </nav>
  );
}
