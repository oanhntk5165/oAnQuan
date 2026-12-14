/* Thêm, tìm kiếm và cập nhật thông tin tài khoản trong cơ sở dữ liệu. */

package com.ltm.oanquan.dao;

import com.ltm.oanquan.model.Users;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class UserDao {

    private static final int MA_LOI_TRUNG_KHOA = 1062;  

    public Users findByUsername(String username) {
        return findOne("SELECT id, username, password_hash, points, rating, created_at FROM users WHERE username = ?",
                username);
    }

    public Users findById(long id) {
        return findOne("SELECT id, username, password_hash, points, rating, created_at FROM users WHERE id = ?", id);
    }

    public List<Users> getLeaderboard(int limit) {
        limit = Math.max(1, Math.min(limit, 100));
        String sql = "SELECT id, username, points, rating, created_at FROM users "
                + "WHERE username <> '__bot__' ORDER BY points DESC, rating DESC, id ASC LIMIT ?";
        try (Connection kn = DatabaseConnection.getConnection();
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

    public long insertUser(String username, String passwordHash) throws UsernameAlreadyExistsException {
        String sql = "INSERT INTO users (username, password_hash) VALUES (?, ?)";
        try (Connection kn = DatabaseConnection.getConnection();
             PreparedStatement ps = kn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            ps.executeUpdate();
            try (ResultSet khoa = ps.getGeneratedKeys()) {
                if (khoa.next()) {
                    return khoa.getLong(1);
                }
                throw new DaoException("Khong lay duoc id vua tao", null);
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == MA_LOI_TRUNG_KHOA) {
                throw new UsernameAlreadyExistsException(username);
            }
            throw new DaoException("Loi khi them nguoi dung", e);
        }
    }

    private Users findOne(String sql, Object thamSo) {
        try (Connection kn = DatabaseConnection.getConnection();
             PreparedStatement ps = kn.prepareStatement(sql)) {
            ps.setObject(1, thamSo);
            try (ResultSet kq = ps.executeQuery()) {
                if (!kq.next()) {
                    return null;
                }
                return mapUser(kq);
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
