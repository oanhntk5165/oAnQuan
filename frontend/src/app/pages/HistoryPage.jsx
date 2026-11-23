/**
 * Trang lịch sử trận của người chơi. Component định dạng kết quả và thời gian,
 * đồng thời cho phép mở phần chi tiết của một trận đã kết thúc.
 */
import { SubPageHeader } from "../../shared/components/AppChrome.jsx";

export default function HistoryPage({ matches = [], onBack }) {
  return (
    <section className="history-page">
      <SubPageHeader title="Lịch sử trận đấu" onBack={onBack} />
      <div className="history-list">
        {matches.map((match, index) => {
          const won = match.myResult === "WIN";
          const draw = match.myResult === "DRAW";
          const resultLabel = won ? "Thắng" : draw ? "Hoà" : "Thua";
          const myScore = match.playerSlot === 0 ? match.score1 : match.score2;
          const opponentScore = match.playerSlot === 0 ? match.score2 : match.score1;
          const pointsChange = match.playerSlot === 0
            ? match.pointsChange1
            : match.pointsChange2;

          return (
            <article className="history-match-card" key={match.matchId}>
              <span className="history-order">{String(index + 1).padStart(2, "0")}</span>
              <span className={`history-result ${won ? "result-win" : draw ? "result-draw" : "result-loss"}`}>
                {resultLabel}
              </span>
              <div className="history-opponent">
                <span className="history-avatar">{match.opponent?.slice(0, 1).toUpperCase()}</span>
                <div><small>ĐỐI THỦ</small><strong>{match.opponent || "Người chơi"}</strong></div>
              </div>
              <div className="history-score">
                <small>TỈ SỐ</small>
                <strong>{myScore ?? "—"}<i>–</i>{opponentScore ?? "—"}</strong>
              </div>
              <div className={`history-rating ${pointsChange > 0 ? "rating-plus" : pointsChange < 0 ? "rating-minus" : ""}`}>
                <small>ĐIỂM RANK</small>
                <strong>{pointsChange > 0 ? "+" : ""}{pointsChange ?? 0}</strong>
              </div>
              <time>
                {match.endedAt
                  ? new Date(match.endedAt).toLocaleString("vi-VN", {
                    dateStyle: "medium",
                    timeStyle: "short",
                  })
                  : ""}
              </time>
            </article>
          );
        })}
        {matches.length === 0 && (
          <div className="leaderboard-empty">Chưa có trận đấu nào được ghi nhận.</div>
        )}
      </div>
    </section>
  );
}
