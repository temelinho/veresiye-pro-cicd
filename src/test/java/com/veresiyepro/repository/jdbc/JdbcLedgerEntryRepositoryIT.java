package com.veresiyepro.repository.jdbc;

import com.veresiyepro.db.DataAccessException;
import com.veresiyepro.model.Customer;
import com.veresiyepro.model.EntryType;
import com.veresiyepro.model.LedgerEntry;
import com.veresiyepro.support.TestDatabase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Hareket tablosu ve bakiye sorguları (gerçek H2)")
class JdbcLedgerEntryRepositoryIT {

    private static final LocalDateTime NOON = LocalDateTime.of(2026, 12, 17, 12, 0);

    private TestDatabase database;
    private JdbcCustomerRepository customers;
    private JdbcLedgerEntryRepository entries;
    private long ayse;
    private long mehmet;

    @BeforeEach
    void setUp() {
        database = TestDatabase.withSchema();
        customers = new JdbcCustomerRepository(database.dataSource());
        entries = new JdbcLedgerEntryRepository(database.dataSource());
        ayse = customer("Ayşe");
        mehmet = customer("Mehmet");
    }

    @AfterEach
    void tearDown() throws Exception {
        database.close();
    }

    private long customer(String name) {
        return customers.save(new Customer(null, name, null, null, BigDecimal.ZERO, NOON)).id();
    }

    private LedgerEntry save(long customerId, EntryType type, String amount, LocalDateTime when) {
        return entries.save(new LedgerEntry(null, customerId, type, new BigDecimal(amount), "Süt, şeker", when));
    }

    @Test
    @DisplayName("[FR-04] hareket bütün alanlarıyla geri okunur")
    void savesAndReads() {
        LedgerEntry saved = save(ayse, EntryType.DEBT, "1250.50", NOON);

        assertThat(entries.findById(saved.id())).contains(saved);
    }

    @Test
    @DisplayName("[FR-06] bakiye borçlardan tahsilatları çıkarır, müşterileri karıştırmaz")
    void computesBalancePerCustomer() {
        save(ayse, EntryType.DEBT, "100.10", NOON);
        save(ayse, EntryType.DEBT, "50.20", NOON);
        save(ayse, EntryType.PAYMENT, "30.05", NOON);
        save(mehmet, EntryType.DEBT, "999.99", NOON);

        assertThat(entries.balanceOf(ayse)).isEqualTo(new BigDecimal("120.25"));
        assertThat(entries.allBalances()).isEqualTo(
                Map.of(ayse, new BigDecimal("120.25"), mehmet, new BigDecimal("999.99")));
    }

    @Test
    @DisplayName("[FR-06] hareketi olmayan müşterinin bakiyesi 0,00'dır")
    void balanceWithoutEntries() {
        assertThat(entries.balanceOf(ayse)).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    @DisplayName("[FR-14] iptal edilen hareket bakiyeden çıkar ama kayıtta kalır")
    void cancelledEntryStaysButDoesNotCount() {
        save(ayse, EntryType.DEBT, "100.00", NOON);
        LedgerEntry wrong = save(ayse, EntryType.DEBT, "900.00", NOON);

        assertThat(entries.cancel(wrong.id(), NOON.plusHours(1))).isTrue();

        assertThat(entries.balanceOf(ayse)).isEqualTo(new BigDecimal("100.00"));
        assertThat(entries.allBalances()).containsEntry(ayse, new BigDecimal("100.00"));
        assertThat(entries.findById(wrong.id())).contains(wrong.cancelledAt(NOON.plusHours(1)));
    }

    @Test
    @DisplayName("[FR-14] ikinci iptal ilk iptal zamanını değiştirmez")
    void secondCancelChangesNothing() {
        LedgerEntry entry = save(ayse, EntryType.DEBT, "100.00", NOON);
        entries.cancel(entry.id(), NOON.plusHours(1));

        assertThat(entries.cancel(entry.id(), NOON.plusHours(5))).isFalse();
        assertThat(entries.findById(entry.id())).contains(entry.cancelledAt(NOON.plusHours(1)));
    }

    @Test
    @DisplayName("[FR-09] hareketler yeniden eskiye, aynı zamandakiler son eklenenden başlayarak sıralanır")
    void ordersNewestFirst() {
        LedgerEntry newest = save(ayse, EntryType.DEBT, "1.00", NOON.plusDays(1));
        LedgerEntry sameTimeFirst = save(ayse, EntryType.DEBT, "2.00", NOON);
        LedgerEntry sameTimeSecond = save(ayse, EntryType.DEBT, "3.00", NOON);
        save(mehmet, EntryType.DEBT, "4.00", NOON);

        assertThat(entries.findByCustomerId(ayse)).containsExactly(newest, sameTimeSecond, sameTimeFirst);
    }

    @Test
    @DisplayName("[FR-04] veritabanı sıfır tutarı ve olmayan müşteriyi kabul etmez")
    void databaseConstraints() {
        assertThatThrownBy(() -> save(ayse, EntryType.DEBT, "0.00", NOON)).isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> save(9999, EntryType.DEBT, "1.00", NOON)).isInstanceOf(DataAccessException.class);
        assertThat(entries.allBalances()).isEmpty();
    }

    @Test
    @DisplayName("[FR-08] hareketi olan müşteri veritabanından doğrudan silinemez")
    void customerWithEntriesIsProtected() {
        save(ayse, EntryType.DEBT, "100.00", NOON);

        assertThatThrownBy(() -> customers.deleteById(ayse)).isInstanceOf(DataAccessException.class);
        assertThat(customers.findById(ayse)).isPresent();
    }
}
