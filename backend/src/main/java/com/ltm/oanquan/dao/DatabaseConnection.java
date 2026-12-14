/* Đọc cấu hình và tạo kết nối JDBC đến cơ sở dữ liệu. */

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


public final class DatabaseConnection {

    private static Properties cauHinh;

    private DatabaseConnection() {
    }

    
    private static synchronized Properties getConfiguration() {
        if (cauHinh == null) {
            Properties p = new Properties();
            loadFromResource(p, "application.properties");
            loadFromFile(p, Path.of("src", "main", "resources", "application.properties"));
            
            overrideFromEnvironment(p, "url", "OANQUAN_DB_URL");
            overrideFromEnvironment(p, "user", "OANQUAN_DB_USER");
            overrideFromEnvironment(p, "password", "OANQUAN_DB_PASSWORD");

            if (p.getProperty("url") == null || p.getProperty("user") == null
                    || p.getProperty("password") == null) {
                throw new DaoException(
                        "Thiếu cấu hình CSDL: cần url, user, password trong application.properties", null);
            }
            cauHinh = p;
        }
        return cauHinh;
    }

    
    private static void overrideFromEnvironment(Properties properties, String key, String envName) {
        String value = System.getenv(envName);
        if (value != null && !value.isBlank())
            properties.setProperty(key, value);
    }

    
    private static void loadFromResource(Properties properties, String fileName) {
        try (InputStream in = DatabaseConnection.class.getClassLoader().getResourceAsStream(fileName)) {
            if (in != null)
                properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new DaoException("Không đọc được cấu hình " + fileName, e);
        }
    }

    
    private static void loadFromFile(Properties properties, Path file) {
        if (!Files.exists(file))
            return;
        try (InputStream in = new FileInputStream(file.toFile());
             InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            throw new DaoException("Không đọc được cấu hình " + file, e);
        }
    }

    
    public static Connection getConnection() throws SQLException {
        Properties p = getConfiguration();
        return DriverManager.getConnection(
                p.getProperty("url"), p.getProperty("user"), p.getProperty("password"));
    }
}
