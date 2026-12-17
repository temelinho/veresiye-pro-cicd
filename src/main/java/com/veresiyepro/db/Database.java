package com.veresiyepro.db;

import org.h2.jdbcx.JdbcConnectionPool;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/** Bağlantı havuzu oluşturma ve şema kurulumu. */
public final class Database {

    public static final String DEFAULT_URL = "jdbc:h2:mem:veresiye;DB_CLOSE_DELAY=-1";

    private Database() {
    }

    public static JdbcConnectionPool createPool(String url) {
        return JdbcConnectionPool.create(url, "sa", "");
    }

    /** classpath'teki schema.sql dosyasını çalıştırır (CREATE ... IF NOT EXISTS, tekrar çalıştırılabilir). */
    public static void initSchema(DataSource dataSource) {
        String script = readResource("/schema.sql");
        try (Connection con = dataSource.getConnection(); Statement st = con.createStatement()) {
            for (String sql : script.split(";")) {
                String stripped = stripComments(sql);
                if (!stripped.isBlank()) {
                    st.execute(stripped);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Şema oluşturulamadı", e);
        }
    }

    public static boolean isHealthy(DataSource dataSource) {
        try (Connection con = dataSource.getConnection()) {
            return con.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }

    private static String stripComments(String sql) {
        StringBuilder sb = new StringBuilder();
        for (String line : sql.split("\\R")) {
            if (!line.trim().startsWith("--")) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString().trim();
    }

    private static String readResource(String path) {
        try (InputStream in = Database.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException(path + " bulunamadı");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
