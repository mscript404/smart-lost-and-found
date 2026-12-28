package lostfound.dao;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnection {

    private static final Properties props = new Properties();

    static {
        try (InputStream in = DBConnection.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            throw new ExceptionInInitializerError("Cannot read db.properties: " + e.getMessage());
        }
    }

    private static String value(String envName, String key) {
        String fromEnv =System.getenv(envName);
        return fromEnv != null ? fromEnv : props.getProperty(key);
    }

    public static Connection getConnection() throws SQLException {
        String url = value("LF_DB_URL", "db.url");
        if (url == null) {
            throw new SQLException("Database settings missing. Create src/main/resources/db.properties from db.properties.example.");
        }
        return DriverManager.getConnection(url, value("LF_DB_USER", "db.user"), value("LF_DB_PASSWORD", "db.password"));
    }
}