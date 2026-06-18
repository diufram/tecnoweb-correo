package com.tecnoweb.correo.shared.infra.db;

import io.github.cdimascio.dotenv.Dotenv;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

public class DatabaseResetter {

    public static void resetPublicSchema() {
        Dotenv dotenv = Dotenv.load();
        String host = dotenv.get("DB_HOST", "localhost");
        String port = dotenv.get("DB_PORT", "5432");
        String database = dotenv.get("DB_DATABASE", "postgres");
        String user = dotenv.get("DB_USER", "postgres");
        String pass = dotenv.get("DB_PASS", "");

        String url = "jdbc:postgresql://" + host + ":" + port + "/" + database;
        try (Connection connection = DriverManager.getConnection(url, user, pass);
                Statement statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA public CASCADE");
            statement.execute("CREATE SCHEMA public");
            statement.execute("GRANT ALL ON SCHEMA public TO public");
            statement.execute("GRANT ALL ON SCHEMA public TO " + quoteIdentifier(user));
        } catch (Exception e) {
            throw new RuntimeException("No se pudo resetear la base de datos", e);
        }
    }

    private static String quoteIdentifier(String value) {
        return '"' + value.replace("\"", "\"\"") + '"';
    }
}
