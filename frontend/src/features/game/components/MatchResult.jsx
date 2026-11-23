/**
 * Trình bày kết quả cuối trận, điểm của từng bên và các lựa chọn chơi lại hoặc rời
 * màn hình. Component nhận kết quả đã tính từ luồng trận thay vì tự xác định thắng thua.
 */
import { useState } from "react";
import Icon from "../../../shared/components/Icon.jsx";


export default function MatchResult({ board, playerSlot, onExit, onReplay, rematchStatus = "none" }) {
  const [missingArt, setMissingArt] = useState(""); // kiểm tra trạng thái hình ảnh (nếu hình ảnh lỗi sẽ hiển thị nội dung thay thế)
  // chế độ chơi
  const local = board.mode === "LOCAL"; 
  const online = board.mode === "RANKED" /* || board.mode === "FRIENDS" */;
  // xác định vị trí người chơi (vị trí đặt bảng điểm)
  const left = local ? 0 : playerSlot;
  const right = 1 - left;
  // kiểm tra hoà
  const draw = board.result === "DRAW" || (local && board.winner === -1);
  // kiểm tra thắng
  const won = local || board.result === (left === 0 ? "P0_WIN" : "P1_WIN");
  // kết quả trận đấu
  const outcome = draw ? "draw" : won ? "win" : "lose";
  // người  chiến thắng
  const winner = draw ? null : local ? board.winner : board.result === "P0_WIN" ? 0 : board.result === "P1_WIN" ? 1 : null;
  // thông báo cuối trận (có thể tái đấu không)
  const unavailable = online && (rematchStatus === "unavailable" || board.rematchUnavailable);
  // chờ đối thủ đồng ý tái đấu
  const waiting = online && rematchStatus === "waiting";
  // xác định tên người chơi
  const leftName = local ? board.playerNames?.[left] || "Người chơi 1" : "Bạn";
  const rightName = board.mode === "BOT" ? "Máy" : board.playerNames?.[right] || "Đối thủ";
  const outcomeLabel = draw ? "Hòa!" : local ? `${board.playerNames?.[board.winner] || "Người chơi"} chiến thắng!` : won ? "Chiến thắng!" : "Thất bại!";
  // thông báo dựa trên trạng thái kết thúc trận đấu
  const notice = unavailable ? "Đối thủ đã rời phòng, không thể tái đấu."
    : waiting ? "Đang chờ đối thủ đồng ý tái đấu."
    : online && board.endReason === "PASS_LIMIT" ? "Ván đấu kết thúc do bỏ lượt hai lần."
    : online && board.endReason === "TIMEOUT" ? "Hết giờ hai lần hoặc không còn nước đi hợp lệ." : "";

  // giao diện cho chế độ local (2 người)
  if (local) return <div className="match-dialog-backdrop result-backdrop local-result-backdrop">
    <section className="match-result result-local" role="dialog" aria-modal="true" aria-labelledby="local-result-title" aria-describedby="local-result-outcome">
      {/* hình ảnh chúc mừng (khi có người chơi thắng)/ hoà */}
      <div className="result-art" aria-hidden="true">
        <img src={draw ? "/images/hoa.svg" : "/images/chuc_mung.svg"} alt="" />
      </div>
      {/* nút thoát */}
      <button className="result-back" onClick={onExit} aria-label="Thoát">
        <Icon name="arrow-left" size={32} />
      </button>
      <h2 id="local-result-title">Kết quả trận đấu</h2>
      <p id="local-result-outcome" className="result-sr-only">{outcomeLabel}</p>
      <div className={`local-winner-card${draw ? " is-draw" : ""}`}>
        {/* vẽ 2 nhánh lá nguyệt quế trên bảng kết quả */}
        {["left", "right"].map((side) => <svg key={side} className={`local-result-laurel ${side}`} viewBox="0 0 100 150" aria-hidden="true">
          <path d="M85 140Q20 115 30 15" fill="none" stroke="#e9a313" strokeWidth="4" />
          {[0, 1, 2, 3, 4].map((leaf) => <g key={leaf} transform={`translate(${30 + leaf * leaf * 2}, ${22 + leaf * 24}) rotate(${-20 + leaf * 13})`}>
            <ellipse cx="-12" cy="-5" rx="8" ry="20" transform="rotate(-38)" fill="#ffc72b" stroke="#eaa113" />
            <ellipse cx="12" cy="-13" rx="7" ry="18" transform="rotate(35)" fill="#ffda45" stroke="#eaa113" />
          </g>)}
        </svg>)}
        {/* hiển thị vương miện cho người chiến thắng */}
        {!draw && <img className="local-winner-crown" src="/images/crown.svg" alt="" />}
        {/* hiển thị người chiến thắng */}
        <strong className="local-winner-name">{draw ? "Cả hai người chơi" : board.playerNames?.[winner] || `Người chơi ${winner + 1}`}</strong>
        {/* hiển thị điểm */}
        <span className="local-winner-score">{draw ? `${board.scores?.[0] ?? 0} – ${board.scores?.[1] ?? 0} điểm` : `${board.scores?.[winner] ?? 0} điểm`}</span>
      </div>
      {/* nút thoát và chơi lại */}
      <div className="result-actions">
        <button className="result-exit" onClick={onExit}>Thoát</button>
        <button className="result-replay" onClick={onReplay}>Chơi lại</button>
      </div>
    </section>
  </div>;

  // giao diện cho bot và chơi online
  return <div className="match-dialog-backdrop result-backdrop">
    <section className={`match-result result-${outcome}`} role="dialog" aria-modal="true" aria-labelledby="match-result-title" aria-describedby="match-result-outcome">
      {/* hiển thị ảnh thắng, thua, hoà */}
      <div className="result-art" aria-hidden="true">
        {missingArt !== outcome && <img src={`/images/${outcome}.svg`} alt="" onError={() => setMissingArt(outcome)} />}
      </div>
      {/* không tải được ảnh sẽ thay bằng chữ */}
      {missingArt === outcome && <div className="result-fallback-outcome" aria-hidden="true">{outcomeLabel}</div>}
      {/* nút thoát */}
      <button className="result-back" onClick={onExit} aria-label="Thoát" title="Thoát">
        <Icon name="arrow-left" size={32} />
      </button>
      
      <h2 id="match-result-title">Kết quả trận đấu</h2>
      <p id="match-result-outcome" className="result-sr-only">{outcomeLabel}</p>

      {/* hiển thị bảng điểm */}
      <div className="result-scoreboard" aria-label="Điểm số">
        {/* hiển thị vương miện nếu người bên trái thắng  */}
        <span className={`result-player-wrap${winner === left ? " is-winner" : ""}`}>
          <span className="result-player" title={leftName}>{leftName}</span>
          {winner === left && <img className="result-crown" src="/images/crown.svg" alt="Người chiến thắng" />}
        </span>
        
        {/* hiển thị tỉ số trận đấu */}
        <strong>{board.scores?.[left] ?? 0}</strong>        
        <span className="result-score-divider" aria-hidden="true">-</span>
        <strong>{board.scores?.[right] ?? 0}</strong>

        {/* hiển thị vương miện nếu người bên phải thắng  */}
        <span className={`result-player-wrap${winner === right ? " is-winner" : ""}`}>
          <span className="result-player" title={rightName}>{rightName}</span>
          {winner === right && <img className="result-crown" src="/images/crown.svg" alt="Người chiến thắng" />}
        </span>
      </div>

      <div className="result-actions">
        <button className="result-exit" onClick={onExit}>Thoát</button>
        {/* nút tái đấu */}
        <button className="result-replay" onClick={onReplay} disabled={unavailable || waiting}>
          {waiting ? "Đang chờ…" : online && rematchStatus === "requested" ? "Đồng ý tái đấu" : "Chơi lại"}
        </button>
      </div>

      {/* hiển thị thông báo */}
      {(notice || local && !draw) && <p className="result-notice" role="status">{notice || outcomeLabel}</p>}
    </section>
  </div>;
}
