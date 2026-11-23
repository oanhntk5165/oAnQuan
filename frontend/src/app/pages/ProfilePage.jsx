/**
 * Trang hồ sơ hiển thị tên, điểm, rating và thống kê trận của tài khoản hiện tại.
 * Dữ liệu được lấy từ props do App tải và chuyển xuống.
 */
import Icon from "../../shared/components/Icon.jsx";

export default function ProfilePage({ auth, modeStats = {} }) {
  const stats = modeStats.RANKED || { games: 0, wins: 0, losses: 0, draws: 0 };
  const winRate = stats.games ? Math.round((stats.wins / stats.games) * 100) : 0;

  return (
    <section className="profile-page">
      <div className="profile-identity-card">
        <img className="profile-frame" src="/images/profile.svg" alt="" aria-hidden="true" />
        <span className="profile-main-avatar">{auth.username?.slice(0, 1).toUpperCase()}</span>
        <h1>{auth.username}</h1>
        <strong className="profile-points">{auth.points ?? 0} điểm</strong>
        <span className="profile-rank">
          <Icon name="user" size={13} />
          {auth.tier || "Tân thủ"}{auth.level ? ` - Cấp ${auth.level}` : ""}
        </span>
      </div>
      <div className="profile-stat-grid">
        <article className="profile-stat-card">
          <div className="profile-stat-heading">
            <span className="profile-stat-icon">♜</span>
            <h2>Thống kê đấu hạng</h2>
            <img src="/images/may.svg" alt="" aria-hidden="true" />
          </div>
          <div className="profile-stat-total">Tổng số trận đấu: <strong>{stats.games}</strong></div>
          <div className="profile-stat-results">
            <div className="profile-result profile-result-win">
              <i aria-hidden="true"><Icon name="trophy" size={20} /></i>
              <span><b>{stats.wins}</b>Thắng</span>
            </div>
            <div className="profile-result profile-result-loss">
              <i aria-hidden="true"><Icon name="close" size={22} /></i>
              <span><b>{stats.losses}</b>Thua</span>
            </div>
            <div className="profile-result profile-result-draw">
              <i aria-hidden="true">=</i>
              <span><b>{stats.draws}</b>Hoà</span>
            </div>
          </div>
          <div className="profile-win-rate">
            <span>Tỷ lệ thắng</span>
            <div
              className="profile-win-track"
              role="progressbar"
              aria-label="Tỷ lệ thắng"
              aria-valuemin={0}
              aria-valuemax={100}
              aria-valuenow={winRate}
            >
              <div style={{ width: `${winRate}%` }} />
            </div>
            <strong>{winRate}%</strong>
          </div>
        </article>
      </div>
    </section>
  );
}
