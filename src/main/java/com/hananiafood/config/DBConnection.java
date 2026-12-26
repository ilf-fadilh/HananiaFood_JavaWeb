package com.hananiafood.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Pengelola koneksi JDBC MySQL dan lokasi direktori penyimpanan file privat.
 * Mendukung override konfigurasi lokal melalui file db.properties (classpath atau working directory).
 */
public final class DBConnection {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/hanania_food_pbo?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Jakarta";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";
    private static final String DEFAULT_PRIVATE_DIR = "${user.home}/hanania_food_pbo_private";

    private static final String DB_URL;
    private static final String DB_USER;
    private static final String DB_PASSWORD;
    private static final Path PRIVATE_STORAGE_DIR;

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError("Driver MySQL com.mysql.cj.jdbc.Driver tidak ditemukan: " + e.getMessage());
        }

        Properties props = loadProperties();
        DB_URL = getTrimmedOrDefault(props, "db.url", DEFAULT_URL);
        DB_USER = getTrimmedOrDefault(props, "db.user", DEFAULT_USER);
        DB_PASSWORD = props.getProperty("db.password", DEFAULT_PASSWORD);

        String rawPrivateDir = getTrimmedOrDefault(props, "storage.private.dir", DEFAULT_PRIVATE_DIR);
        String userHome = System.getProperty("user.home", ".");
        String expandedDir = rawPrivateDir.replace("${user.home}", userHome);
        PRIVATE_STORAGE_DIR = Paths.get(expandedDir).toAbsolutePath().normalize();
    }

    private DBConnection() {
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream in = DBConnection.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                props.load(in);
                return props;
            }
        } catch (IOException ignored) {
            // Fallback ke file working directory atau nilai default.
        }

        Path workingDirFile = Paths.get("db.properties");
        if (Files.isRegularFile(workingDirFile)) {
            try (InputStream in = Files.newInputStream(workingDirFile)) {
                props.load(in);
            } catch (IOException ignored) {
                // Gunakan nilai default jika file lokal tidak terbaca.
            }
        }
        return props;
    }

    private static String getTrimmedOrDefault(Properties props, String key, String defaultValue) {
        String value = props.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        return value.trim();
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }

    public static Path getPrivateStorageDir() {
        return PRIVATE_STORAGE_DIR;
    }
}
