/**
 * Trang bảng xếp hạng: trình bày danh sách người chơi theo thứ tự backend trả về,
 * kèm điểm và bậc hạng để người dùng so sánh thành tích.
 */
import { SubPageHeader } from "../../shared/components/AppChrome.jsx";

export default function LeaderboardPage({ players = [], currentUsername, onBack }) {
  return (
    <section className="leaderboard-page">
      <SubPageHeader title="Bảng xếp hạng" onBack={onBack} />
      <div className="leaderboard-card">
        <div className="leaderboard-row leaderboard-head">
          <span>Hạng</span><span>Người chơi</span><span>Điểm</span><span>Rank</span>
        </div>
        {players.map((player, index) => (
          <div
            className={`leaderboard-row ${player.username === currentUsername ? "is-self" : ""}`}
            key={`${player.username}-${index}`}
          >
            <span className={`leaderboard-position position-${index + 1}`}>
              {String(index + 1).padStart(2, "0")}
            </span>
            <span className="leaderboard-player">
              <span className="leaderboard-avatar">{player.username?.slice(0, 1).toUpperCase()}</span>
              <strong>{player.username}</strong>
            </span>
            <strong className="leaderboard-points">{player.points}</strong>
            <span className="leaderboard-tier">{player.tier} · Cấp {player.level}</span>
          </div>
        ))}
        {players.length === 0 && (
          <div className="leaderboard-empty">Chưa có dữ liệu xếp hạng.</div>
        )}
      </div>
    </section>
  );
}
