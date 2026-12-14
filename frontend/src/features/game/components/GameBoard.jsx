/* Hiển thị bàn chơi, các ô quân và thao tác chọn ô, hướng đi. */

const PEBBLE_IMAGES = [
  "/images/pebble.svg",
  "/images/pebble-green.svg",
  "/images/pebble-coral.svg",
  "/images/pebble-teal.svg",
];
const QUAN_VALUE = 10; 


export function Pit({
  index, 
  board, 
  disabled, 
  legal = false, 
  selected = false, 
  onClick, 
  onChooseDirection, 
}) {
  const quanPit = index === 0 || index === 6; 
  const seedCount = board.dan?.[index] ?? 0; 

  return (
    <div className={`pit-shell ${legal ? "pit-shell-legal" : ""} ${selected ? "pit-shell-selected" : ""}`}>
      
      <button
        className={`pit ${quanPit ? "pit-quan" : ""} ${disabled ? "pit-disabled" : "pit-playable"} ${legal ? "pit-legal" : ""} ${selected ? "pit-selected" : ""}`}
        disabled={disabled}
        aria-pressed={selected}
        onClick={onClick}
        aria-label={`${quanPit ? "Ô quan" : `Ô ${index}`}, ${seedCount} quân`}>
        
        
        <span className="seed-count">{seedCount}</span>
        
        <span className="seed-stack" aria-hidden="true">{Array.from({ length: Math.min(seedCount, 12) }, (_, seed) =>
          <img key={`${index}-${seed}`} src={PEBBLE_IMAGES[(seed + index) % PEBBLE_IMAGES.length]} alt="" draggable="false" />)}
        </span>
        
        {board.quan?.[index] && <img className="quan-stone" src="/images/quan.svg" alt="" aria-hidden="true" title="Quân quan" />}
      </button>

      
      {!disabled && selected && onChooseDirection && (
        <div className="pit-direction-tools" onClick={(event) => event.stopPropagation()}>
          
          <button type="button" className="pit-direction-button left" aria-label="Rải sang trái" onClick={(event) => {
            event.stopPropagation();
            onChooseDirection(-1);
          }}>←</button>

          
          <button type="button" className="pit-direction-button right" aria-label="Rải sang phải" onClick={(event) => {
            event.stopPropagation();
            onChooseDirection(1);
          }}>→</button>
        </div>
      )}
    </div>
  );
}


export function StorePit({ board, index }) {
  
  const seedCount = board.dan?.[index] ?? 0;
  
  const totalValue = seedCount + (board.quan?.[index] ? QUAN_VALUE : 0);

  return (
    <div className="store-pit">
      
      <span className="store-number">{totalValue}</span>
      
      <span className="seed-stack store-seed-stack" aria-hidden="true">{Array.from({ length: Math.min(seedCount, 12) }, (_, seed) =>
        <img key={`${index}-${seed}`} src={PEBBLE_IMAGES[(seed + index) % PEBBLE_IMAGES.length]} alt="" draggable="false" />)}
      </span>
      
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
