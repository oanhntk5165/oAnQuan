/**
 * Truy vấn bảng {@code users}: tìm tài khoản, lưu tài khoản mới và đọc bảng xếp hạng.
 * Lớp chỉ ánh xạ dữ liệu SQL sang {@link Users}; quy tắc đăng nhập thuộc tầng service.
 */
package com.ltm.oanquan.dao;

import com.ltm.oanquan.model.Users;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Truy vấn và ghi tài khoản trong bảng {@code users}; không chứa quy tắc nghiệp vụ. */
public class UserDao {

    private static final int MA_LOI_TRUNG_KHOA = 1062;  

    /** Tìm tài khoản theo username; trả về {@code null} khi không tồn tại. */
    public Users timTheoTen(String tenDangNhap) {
        return timMot("SELECT id, username, password_hash, points, rating, created_at FROM users WHERE username = ?",
                tenDangNhap);
    }

    /** Tìm tài khoản theo khóa chính; trả về {@code null} khi không tồn tại. */
    public Users timTheoId(long id) {
        return timMot("SELECT id, username, password_hash, points, rating, created_at FROM users WHERE id = ?", id);
    }

    /** Đọc bảng xếp hạng theo điểm rồi rating; giới hạn đầu vào trong khoảng 1–100. */
    public List<Users> bangRanking(int gioiHan) {
        int limit = Math.max(1, Math.min(gioiHan, 100));
        String sql = "SELECT id, username, points, rating, created_at FROM users "
                + "WHERE username <> '__bot__' ORDER BY points DESC, rating DESC, id ASC LIMIT ?";
        try (Connection kn = DatabaseConnection.layKetNoi();
             PreparedStatement ps = kn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet kq = ps.executeQuery()) {
                List<Users> users = new ArrayList<>();
                while (kq.next()) {
                    users.add(new Users(kq.getLong("id"), kq.getString("username"),
                            null, kq.getInt("points"), kq.getInt("rating"),
                            kq.getTimestamp("created_at").toInstant()));
                }
                return users;
            }
        } catch (SQLException e) {
            throw new DaoException("Loi khi truy van bang xep hang", e);
        }
    }

    /** Lưu tài khoản với mật khẩu đã băm và trả về ID do MySQL cấp. */
    public long them(String tenDangNhap, String matKhauBam) throws UsernameAlreadyExistsException {
        String sql = "INSERT INTO users (username, password_hash) VALUES (?, ?)";
        try (Connection kn = DatabaseConnection.layKetNoi();
             PreparedStatement ps = kn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, tenDangNhap);
            ps.setString(2, matKhauBam);
            ps.executeUpdate();
            try (ResultSet khoa = ps.getGeneratedKeys()) {
                if (khoa.next()) {
                    return khoa.getLong(1);
                }
                throw new DaoException("Khong lay duoc id vua tao", null);
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == MA_LOI_TRUNG_KHOA) {
                throw new UsernameAlreadyExistsException(tenDangNhap);
            }
            throw new DaoException("Loi khi them nguoi dung", e);
        }
    }

    /** Thực thi truy vấn một bản ghi và chuyển kết quả thành model {@link Users}. */
    private Users timMot(String sql, Object thamSo) {
        try (Connection kn = DatabaseConnection.layKetNoi();
             PreparedStatement ps = kn.prepareStatement(sql)) {
            ps.setObject(1, thamSo);
            try (ResultSet kq = ps.executeQuery()) {
                if (!kq.next()) {
                    return null;
                }
                return docNguoiDung(kq);
            }
        } catch (SQLException e) {
            throw new DaoException("Loi khi truy van nguoi dung", e);
        }
    }

    /** Ánh xạ các cột user đã chọn sang model; truy vấn leaderboard có thể không lấy hash. */
    private Users docNguoiDung(ResultSet kq) throws SQLException {
        return new Users(kq.getLong("id"), kq.getString("username"),
                kq.getString("password_hash"), kq.getInt("points"), kq.getInt("rating"),
                kq.getTimestamp("created_at").toInstant());
    }
}
