package com.veresiyepro.repository.jdbc;

import com.veresiyepro.db.DataAccessException;
import com.veresiyepro.model.Customer;
import com.veresiyepro.support.TestDatabase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Müşteri tablosu (gerçek H2)")
class JdbcCustomerRepositoryIT {

    private static final LocalDateTime CREATED = LocalDateTime.of(2026, 12, 17, 12, 30);

    private TestDatabase database;
    private JdbcCustomerRepository customers;

    @BeforeEach
    void setUp() {
        database = TestDatabase.withSchema();
        customers = new JdbcCustomerRepository(database.dataSource());
    }

    @AfterEach
    void tearDown() throws Exception {
        database.close();
    }

    private Customer save(String name, String phone) {
        return customers.save(new Customer(null, name, phone, null, new BigDecimal("0.00"), CREATED));
    }

    @Test
    @DisplayName("[FR-01] kaydedilen müşteri bütün alanlarıyla ve Türkçe harfleriyle geri okunur")
    void savesAndReadsAllFields() {
        Customer saved = customers.save(new Customer(null, "Işıl Çağrı Öğüş", "05321112233", "isil@example.com",
                new BigDecimal("1500.50"), CREATED));

        assertThat(saved.id()).isPositive();
        assertThat(customers.findById(saved.id())).contains(saved);
        assertThat(customers.findByPhone("05321112233")).contains(saved);
    }

    @Test
    @DisplayName("[FR-02] veritabanı aynı telefonu ikinci kez kabul etmez")
    void phoneIsUnique() {
        save("Ayşe", "05321112233");

        assertThatThrownBy(() -> save("Mehmet", "05321112233")).isInstanceOf(DataAccessException.class);
        assertThat(customers.findAll()).hasSize(1);
    }

    @Test
    @DisplayName("[FR-01] telefonu olmayan birden fazla müşteri kaydedilebilir")
    void severalCustomersWithoutPhone() {
        save("Ayşe", null);
        save("Mehmet", null);

        assertThat(customers.findAll()).extracting(Customer::phone).containsExactly(null, null);
    }

    @Test
    @DisplayName("[FR-13] güncelleme yalnızca o müşteriyi değiştirir, kayıt tarihini korur")
    void updatesOnlyThatCustomer() {
        Customer ayse = save("Ayşe", "05321112233");
        Customer mehmet = save("Mehmet", null);

        boolean updated = customers.update(new Customer(ayse.id(), "Ayşe Demir", null, "ayse@example.com",
                new BigDecimal("100.00"), LocalDateTime.of(2030, 1, 1, 0, 0)));

        assertThat(updated).isTrue();
        assertThat(customers.findById(ayse.id())).contains(new Customer(ayse.id(), "Ayşe Demir", null,
                "ayse@example.com", new BigDecimal("100.00"), CREATED));
        assertThat(customers.findById(mehmet.id())).contains(mehmet);
    }

    @Test
    @DisplayName("[FR-08] silinen müşteri bulunamaz, olmayan kayıtta false döner")
    void deletes() {
        Customer ayse = save("Ayşe", null);

        assertThat(customers.deleteById(ayse.id())).isTrue();
        assertThat(customers.findById(ayse.id())).isEmpty();
        assertThat(customers.deleteById(ayse.id())).isFalse();
    }
}
