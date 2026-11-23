/**
 * Vẽ bàn cờ từ trạng thái thật hoặc trạng thái trung gian của hoạt ảnh. Component
 * nhận danh sách ô hợp lệ và callback từ GameScreen, rồi chuyển thao tác chọn ô,
 * chọn hướng rải về bộ điều khiển trận.
 */
const PEBBLE_IMAGES = [
  "/images/pebble.svg",
  "/images/pebble-green.svg",
  "/images/pebble-coral.svg",
  "/images/pebble-teal.svg",
];
const QUAN_VALUE = 10; // giá trị quy đổi quân quan

// hiển tị một ô trên bàn cờ
// Mỗi ô nhận dữ liệu bàn cờ và trạng thái tương tác, rồi báo lựa chọn ô/hướng qua callback.
export function Pit({
  index, // vị trí ô trên bàn cờ
  board, // dữ liệu bàn cờ hiện tại
  disabled, // check vô hiệu hoá
  legal = false, // check được phép chọn
  selected = false, // check ô được chọn
  onClick, // hàm xử lý khi nhấn
  onChooseDirection, // hàm chọn hướng rải quân
}) {
  const quanPit = index === 0 || index === 6; // kiểm tra có phải ô quan
  const seedCount = board.dan?.[index] ?? 0; // lấy số quân tại ô dân đang xét

  return (
    <div className={`pit-shell ${legal ? "pit-shell-legal" : ""} ${selected ? "pit-shell-selected" : ""}`}>
      {/* nút các ô dân (luôn có/ô quan/ô bị khoá/ ô không bị khoá/ ô hợp lệ/ ô đang được chọn) */}
      <button
        className={`pit ${quanPit ? "pit-quan" : ""} ${disabled ? "pit-disabled" : "pit-playable"} ${legal ? "pit-legal" : ""} ${selected ? "pit-selected" : ""}`}
        disabled={disabled}
        aria-pressed={selected}
        onClick={onClick}
        aria-label={`${quanPit ? "Ô quan" : `Ô ${index}`}, ${seedCount} quân`}>
        
        {/* hiển thị số quân trong ô */}
        <span className="seed-count">{seedCount}</span>
        {/* hiển thị hình ảnh quân (giới hạn hiển thị là 12 hình) */}
        <span className="seed-stack" aria-hidden="true">{Array.from({ length: Math.min(seedCount, 12) }, (_, seed) =>
          <img key={`${index}-${seed}`} src={PEBBLE_IMAGES[(seed + index) % PEBBLE_IMAGES.length]} alt="" draggable="false" />)}
        </span>
        {/* hiển thị quân quan */}
        {board.quan?.[index] && <img className="quan-stone" src="/images/quan.svg" alt="" aria-hidden="true" title="Quân quan" />}
      </button>

      {/* chọn hướng rải quân */}
      {!disabled && selected && onChooseDirection && (
        <div className="pit-direction-tools" onClick={(event) => event.stopPropagation()}>
          {/* nút rải sang trái */}
          <button type="button" className="pit-direction-button left" aria-label="Rải sang trái" onClick={(event) => {
            event.stopPropagation();
            onChooseDirection(-1);
          }}>←</button>

          {/* nút rải sang phỉa */}
          <button type="button" className="pit-direction-button right" aria-label="Rải sang phải" onClick={(event) => {
            event.stopPropagation();
            onChooseDirection(1);
          }}>→</button>
        </div>
      )}
    </div>
  );
}

// hiển thị các quân đã thu được
// Ô kho hiển thị quân đã thu và tổng điểm quy đổi của một ô.
export function StorePit({ board, index }) {
  // lấy số quân ở vị trí index
  const seedCount = board.dan?.[index] ?? 0;
  // tính tổng điểm đã đạt được
  const totalValue = seedCount + (board.quan?.[index] ? QUAN_VALUE : 0);

  return (
    <div className="store-pit">
      {/* hiển thị tổng điểm */}
      <span className="store-number">{totalValue}</span>
      {/* hiển thị quân dân */}
      <span className="seed-stack store-seed-stack" aria-hidden="true">{Array.from({ length: Math.min(seedCount, 12) }, (_, seed) =>
        <img key={`${index}-${seed}`} src={PEBBLE_IMAGES[(seed + index) % PEBBLE_IMAGES.length]} alt="" draggable="false" />)}
      </span>
      {/* hiển thị quân quan */}
      {board.quan?.[index] && <img className="store-stone" src="/images/quan.svg" alt="" aria-hidden="true" title="Quân quan" />}
    </div>
  );
}


export function MatchBoard({
  board, visualBoard, usesTopbarLayout, rightQuanPit, leftQuanPit, topPits,
  bottomPits, selectedPit, legalPits, playerSlot, topSlot, isAnimating,
  isTurnNoticeVisible, handlePitSelection, sendMove, gameStatus, turnNotice,
}) {
  return (
    <>
<section
    className={`match-main ${usesTopbarLayout ? "bot-match-main" : ""}`}
>
  <div className="board-wrap">
    <div className="board-frame">
      <StorePit board={visualBoard} index={rightQuanPit} />

      <div className="pit-row pit-row-top">
        {topPits.map((pit) => {
          const isSelected = selectedPit === pit;
          const isLegal =
              legalPits.includes(pit) && board.turn === playerSlot;
          return (
              <Pit
                  key={pit}
                  index={pit}
                  board={visualBoard}
                  disabled={board.mode === "LOCAL"
                      ? isAnimating || isTurnNoticeVisible || board.turn !== topSlot || board.gameOver || !board.dan?.[pit]
                      : !isLegal}
                  legal={isLegal}
                  selected={isSelected}
                  onClick={() => handlePitSelection(pit)}
                  onChooseDirection={(direction) => sendMove(direction)}
              />
          );
        })}
      </div>
      <div className="pit-row pit-row-bottom">
        {bottomPits.map((pit) => {
          const isSelected = selectedPit === pit;
          const isLegal =
              legalPits.includes(pit) && board.turn === playerSlot;
          return (
              <Pit
                  key={pit}
                  index={pit}
                  board={visualBoard}
                  disabled={board.mode === "LOCAL"
                      ? isAnimating || isTurnNoticeVisible || board.turn !== playerSlot || board.gameOver || !board.dan?.[pit]
                      : !isLegal}
                  legal={isLegal}
                  selected={isSelected}
                  onClick={() => handlePitSelection(pit)}
                  onChooseDirection={(direction) => sendMove(direction)}
              />
          );
        })}
      </div>

      <StorePit board={visualBoard} index={leftQuanPit} />
    </div>
  </div>
</section>
{usesTopbarLayout && board.mode !== "BOT" && (
    <div className="bot-game-status" role="status" aria-live="polite">
      {gameStatus}
    </div>
)}
{isTurnNoticeVisible && (
    <div
        className="turn-announcement"
        role="status"
        aria-live="assertive"
    >
      <span>
        {board.mode === "LOCAL"
          ? `Lượt của ${board.playerNames?.[turnNotice] || `Người chơi ${turnNotice + 1}`}`
          : turnNotice === playerSlot
            ? "Lượt của bạn"
            : board.mode === "BOT"
              ? "Lượt của máy"
              : "Lượt của đối thủ"}
      </span>
    </div>
)}
    </>
  );
}
