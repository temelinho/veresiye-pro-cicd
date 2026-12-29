package com.veresiyepro.support;

import com.veresiyepro.db.Database;
import org.h2.jdbcx.JdbcConnectionPool;

import javax.sql.DataSource;
import java.util.UUID;

/** Her teste özel, boş ve gerçek bir H2 veritabanı. Kapatılınca silinir; testler birbirini etkilemez. */
public final class TestDatabase implements AutoCloseable {

    private final JdbcConnectionPool pool;

    private TestDatabase(JdbcConnectionPool pool) {
        this.pool = pool;
    }

    /** Tabloları henüz oluşturulmamış veritabanı. */
    public static TestDatabase empty() {
        return new TestDatabase(Database.createPool(newUrl()));
    }

    /** Uygulamanın kendi schema.sql dosyasıyla kurulmuş veritabanı. */
    public static TestDatabase withSchema() {
        TestDatabase database = empty();
        Database.initSchema(database.pool);
        return database;
    }

    public static String newUrl() {
        return "jdbc:h2:mem:test-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
    }

    public DataSource dataSource() {
        return pool;
    }

    @Override
    public void close() throws Exception {
        try (var connection = pool.getConnection(); var statement = connection.createStatement()) {
            statement.execute("SHUTDOWN");
        } finally {
            pool.dispose();
        }
    }
}
