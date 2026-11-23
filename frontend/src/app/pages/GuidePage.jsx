/**
 * Trang hướng dẫn luật Ô ăn quan và cách thao tác trên bàn cờ, giúp người chơi
 * hiểu mục tiêu, cách rải quân và cách tính kết quả trước khi bắt đầu.
 */
import { SubPageHeader } from "../../shared/components/AppChrome.jsx";

const STEPS = [
  ["01", "Chọn ô và hướng đi", "Đến lượt, chọn một ô dân bên phía mình đang có quân. Chọn rải theo chiều thuận hoặc ngược trên vòng bàn cờ."],
  ["02", "Rải quân", "Bốc toàn bộ quân trong ô đã chọn, rải lần lượt mỗi ô một quân theo hướng đã chọn. Nếu ô kế tiếp có quân dân, bốc số quân đó lên và rải tiếp."],
  ["03", "Ăn quân", "Khi quân cuối dừng trước một ô trống, bạn ăn quân ở ô có quân ngay sau ô trống đó. Có thể tiếp tục ăn theo từng cặp ô trống rồi ô có quân; dừng khi gặp hai ô trống liền nhau."],
  ["04", "Ô quan và kết thúc", "Nếu ô kế tiếp là ô quan còn quân, lượt đi dừng lại. Khi cả hai ô quan đã hết, ván kết thúc. Quân dân còn trên phần bàn của mỗi bên được cộng cho bên đó; ai nhiều điểm hơn sẽ thắng."],
];

export default function GuidePage({ onBack }) {
  return (
    <section className="guide-page">
      <SubPageHeader title="Hướng dẫn chơi" onBack={onBack} />
      <div className="guide-intro-card">
        <div>
          <strong>Bàn cờ và cách tính điểm</strong>
          <p>10 ô dân, mỗi ô có 5 quân; 2 ô Quan ở 2 đầu, mỗi ô có 1 quân. Quân quan tính 10 điểm, quân dân tính 1 điểm.</p>
        </div>
      </div>
      <div className="guide-steps">
        {STEPS.map(([number, title, description]) => (
          <article className="guide-step-card" key={number}>
            <div className="guide-step-header">
              <span className="guide-step-number">{number}</span>
              <h2>{title}</h2>
            </div>
            <p>{description}</p>
          </article>
        ))}
      </div>
      <div className="guide-notes">
        <div className="guide-note">
          <strong>Hết quân để đi?</strong>
          <p>Nếu 5 ô dân đều trống, dùng 5 điểm để rải bù mỗi ô 1 quân. Không đủ điểm thì thua.</p>
        </div>
      </div>
    </section>
  );
}
