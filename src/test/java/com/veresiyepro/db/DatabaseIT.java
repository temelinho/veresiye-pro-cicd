package com.veresiyepro.db;

import com.veresiyepro.model.Customer;
import com.veresiyepro.repository.jdbc.JdbcCustomerRepository;
import com.veresiyepro.repository.jdbc.JdbcLedgerEntryRepository;
import com.veresiyepro.support.TestDatabase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Veritabanı kurulumu (gerçek H2)")
class DatabaseIT {

    /** E-posta ve iptal sütunları eklenmeden önceki tablolar. */
    private static final String OLD_SCHEMA = """
            CREATE TABLE customer (
                id BIGINT AUTO_INCREMENT PRIMARY KEY, full_name VARCHAR(100) NOT NULL, phone VARCHAR(11) UNIQUE,
                credit_limit DECIMAL(12,2) DEFAULT 0 NOT NULL, created_at TIMESTAMP NOT NULL);
            CREATE TABLE ledger_entry (
                id BIGINT AUTO_INCREMENT PRIMARY KEY, customer_id BIGINT NOT NULL REFERENCES customer (id),
                entry_type VARCHAR(10) NOT NULL, amount DECIMAL(12,2) NOT NULL, description VARCHAR(200),
                created_at TIMESTAMP NOT NULL);
            INSERT INTO customer (full_name, phone, created_at) VALUES ('Ayşe', '05321112233', '2026-01-01 10:00:00');
            INSERT INTO ledger_entry (customer_id, entry_type, amount, created_at)
                VALUES (1, 'DEBT', 75.50, '2026-01-02 10:00:00');
            """;

    @Test
    @DisplayName("[FR-14][FR-18] eski veritabanı kayıtları kaybolmadan yeni sürüme geçer")
    void upgradesOldDatabaseKeepingData() throws Exception {
        try (TestDatabase database = TestDatabase.empty()) {
            try (var connection = database.dataSource().getConnection(); var statement = connection.createStatement()) {
                statement.execute(OLD_SCHEMA);
            }

            Database.initSchema(database.dataSource());
            Database.initSchema(database.dataSource());   // her açılışta yeniden çalışır, kayıtları silmemeli

            Customer customer = new JdbcCustomerRepository(database.dataSource()).findById(1).orElseThrow();
            assertThat(customer.fullName()).isEqualTo("Ayşe");
            assertThat(customer.email()).isNull();
            var entries = new JdbcLedgerEntryRepository(database.dataSource());
            assertThat(entries.balanceOf(1)).isEqualTo(new BigDecimal("75.50"));
            assertThat(entries.findByCustomerId(1)).singleElement().matches(e -> !e.isCancelled());
        }
    }

    @Test
    @DisplayName("[FR-11] sağlık kontrolü çalışan ve ulaşılamayan veritabanını ayırt eder")
    void healthReportsUnreachableDatabase() throws Exception {
        try (TestDatabase database = TestDatabase.withSchema()) {
            assertThat(Database.isHealthy(database.dataSource())).isTrue();
        }
        // IFEXISTS: veritabanı yoksa oluşturmaz, bağlantı hatası verir
        var unreachable = Database.createPool("jdbc:h2:mem:olmayan;IFEXISTS=TRUE");
        assertThat(Database.isHealthy(unreachable)).isFalse();
        unreachable.dispose();
    }
}
