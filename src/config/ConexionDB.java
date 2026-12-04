package config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConexionDB {

    private static String url;
    private static String user;
    private static String password;

    public static void configurar(String nuevaUrl, String nuevoUser, String nuevaPassword) {
        url = nuevaUrl;
        user = nuevoUser;
        password = nuevaPassword;
    }

    public static boolean estaConfigurada() {
        return url != null && !url.isBlank() && user != null && !user.isBlank();
    }

    public static Connection getConnection() throws SQLException {
        if (!estaConfigurada()) {
            throw new SQLException("La conexión a la base de datos no ha sido configurada.");
        }
        return DriverManager.getConnection(url, user, password);
    }

    public static void probarConexion() throws SQLException {
        try (Connection conn = getConnection()) {
            if (conn == null || conn.isClosed()) {
                throw new SQLException("No se pudo abrir la conexión con PostgreSQL.");
            }
        }
    }
}