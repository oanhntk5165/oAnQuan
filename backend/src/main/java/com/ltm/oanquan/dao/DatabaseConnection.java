/**
 * Nơi tập trung nạp cấu hình kết nối JDBC và mở kết nối MySQL. Các DAO gọi lớp này
 * để dùng chung một cách đọc cấu hình và không tự tạo thông tin kết nối riêng.
 */
package com.ltm.oanquan.dao;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Nạp cấu hình JDBC một lần (tài nguyên, file ngoài, rồi biến môi trường) và mở kết nối MySQL.
 */
public final class DatabaseConnection {

    private static Properties cauHinh;

    private DatabaseConnection() {
    }

    /** Nạp một lần theo thứ tự classpath, file dự án, rồi biến môi trường ưu tiên cao nhất. */
    private static synchronized Properties layCauHinh() {
        if (cauHinh == null) {
            Properties p = new Properties();
            napTuTaiNguyen(p, "application.properties");
            napTuFile(p, Path.of("src", "main", "resources", "application.properties"));
            // Môi trường triển khai: biến môi trường ghi đè file cấu hình (không để mật khẩu thật trong mã nguồn)
            ghiDeTuMoiTruong(p, "url", "OANQUAN_DB_URL");
            ghiDeTuMoiTruong(p, "user", "OANQUAN_DB_USER");
            ghiDeTuMoiTruong(p, "password", "OANQUAN_DB_PASSWORD");

            if (p.getProperty("url") == null || p.getProperty("user") == null
                    || p.getProperty("password") == null) {
                throw new DaoException(
                        "Thiếu cấu hình CSDL: cần url, user, password trong application.properties", null);
            }
            cauHinh = p;
        }
        return cauHinh;
    }

    /** Chỉ ghi đè cấu hình khi biến môi trường được đặt giá trị không rỗng. */
    private static void ghiDeTuMoiTruong(Properties properties, String key, String envName) {
        String value = System.getenv(envName);
        if (value != null && !value.isBlank())
            properties.setProperty(key, value);
    }

    /** Đọc application.properties từ classpath theo UTF-8 nếu tài nguyên tồn tại. */
    private static void napTuTaiNguyen(Properties properties, String fileName) {
        try (InputStream in = DatabaseConnection.class.getClassLoader().getResourceAsStream(fileName)) {
            if (in != null)
                properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new DaoException("Không đọc được cấu hình " + fileName, e);
        }
    }

    /** Đọc file cấu hình trong workspace; giá trị file này ghi đè tài nguyên classpath. */
    private static void napTuFile(Properties properties, Path file) {
        if (!Files.exists(file))
            return;
        try (InputStream in = new FileInputStream(file.toFile());
             InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            throw new DaoException("Không đọc được cấu hình " + file, e);
        }
    }

    /** Mở connection mới; caller chịu trách nhiệm đóng bằng try-with-resources. */
    public static Connection layKetNoi() throws SQLException {
        Properties p = layCauHinh();
        return DriverManager.getConnection(
                p.getProperty("url"), p.getProperty("user"), p.getProperty("password"));
    }
}
