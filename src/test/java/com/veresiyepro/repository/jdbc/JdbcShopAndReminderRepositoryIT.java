package com.veresiyepro.repository.jdbc;

import com.veresiyepro.model.Customer;
import com.veresiyepro.model.Reminder;
import com.veresiyepro.model.ReminderTemplate;
import com.veresiyepro.model.ShopProfile;
import com.veresiyepro.support.TestDatabase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Dükkân ve hatırlatma tabloları (gerçek H2)")
class JdbcShopAndReminderRepositoryIT {

    private static final LocalDateTime NOON = LocalDateTime.of(2026, 12, 17, 12, 0);

    private TestDatabase database;
    private JdbcShopProfileRepository profiles;
    private JdbcReminderRepository reminders;

    @BeforeEach
    void setUp() {
        database = TestDatabase.withSchema();
        profiles = new JdbcShopProfileRepository(database.dataSource());
        reminders = new JdbcReminderRepository(database.dataSource());
    }

    @AfterEach
    void tearDown() throws Exception {
        database.close();
    }

    @Test
    @DisplayName("[FR-17] dükkân bilgisi ikinci kayıtta eklenmez, değiştirilir")
    void shopProfileIsReplaced() {
        assertThat(profiles.find()).isEmpty();
        profiles.save(new ShopProfile("Eski Market", "Ali", "05550000000", "eski@example.com"));

        ShopProfile current = new ShopProfile("Yeni Market", "Şule Işık", null, null);
        profiles.save(current);

        assertThat(profiles.find()).contains(current);
    }

    @Test
    @DisplayName("[FR-19] çok satırlı hatırlatma şablonu olduğu gibi saklanır ve değiştirilir")
    void templateIsReplaced() {
        assertThat(reminders.findTemplate()).isEmpty();
        reminders.saveTemplate(new ReminderTemplate("Eski", "Eski"));

        ReminderTemplate current = new ReminderTemplate("Borcunuz", "Sayın {müşteri},\n\nborcunuz {borç}.");
        reminders.saveTemplate(current);

        assertThat(reminders.findTemplate()).contains(current);
    }

    @Test
    @DisplayName("[FR-19] hatırlatmalar yeniden eskiye döner ve müşteriyle birlikte silinir")
    void remindersAreOrderedAndDeletedWithCustomer() {
        JdbcCustomerRepository customers = new JdbcCustomerRepository(database.dataSource());
        long id = customers.save(new Customer(null, "Ayşe", null, "ayse@example.com", BigDecimal.ZERO, NOON)).id();
        Reminder newer = reminders.save(new Reminder(null, id, "ayse@example.com", "K", "M", NOON.plusDays(1), true));
        Reminder older = reminders.save(new Reminder(null, id, "ayse@example.com", "K", "M", NOON, false));

        assertThat(reminders.findByCustomerId(id)).containsExactly(newer, older);

        customers.deleteById(id);
        assertThat(reminders.findByCustomerId(id)).isEmpty();
    }
}
