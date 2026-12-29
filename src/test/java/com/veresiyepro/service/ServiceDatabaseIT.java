package com.veresiyepro.service;

import com.veresiyepro.App;
import com.veresiyepro.model.LedgerEntry;
import com.veresiyepro.model.LedgerSummary;
import com.veresiyepro.support.FakeMailSender;
import com.veresiyepro.support.TestDatabase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Servisler ve gerçek veritabanı birlikte")
class ServiceDatabaseIT {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-17T09:30:00Z"), ZoneId.of("Europe/Istanbul"));

    private final FakeMailSender mail = new FakeMailSender();
    private TestDatabase database;
    private App app;

    @BeforeEach
    void setUp() {
        database = TestDatabase.withSchema();
        app = App.create(database.dataSource(), CLOCK, mail, "test");
    }

    @AfterEach
    void tearDown() throws Exception {
        database.close();
    }

    private long customer(String name, String limit) {
        return app.customers().register(name, "", "musteri@example.com", limit).customer().id();
    }

    private void assertBalance(long id, String expected) {
        assertThat(app.customers().getAccount(id).balance()).isEqualTo(new BigDecimal(expected));
    }

    /** Aynı işi aynı anda başlatır; iş kuralına takılmadan bitenlerin sayısını döner. */
    private static int runTogether(int count, Callable<?> work) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(count);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Boolean>> results = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    try {
                        work.call();
                        return true;
                    } catch (BusinessRuleException e) {
                        return false;
                    }
                }));
            }
            start.countDown();
            int succeeded = 0;
            for (Future<Boolean> result : results) {
                succeeded += result.get(30, TimeUnit.SECONDS) ? 1 : 0;
            }
            return succeeded;
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @DisplayName("[FR-04][FR-05][FR-06][FR-08] borç, tahsilat, hesap kapatma ve silme akışı")
    void fullAccountLifecycle() {
        long id = customer("Ayşe Yılmaz", "");
        app.ledger().recordDebt(id, "450,75", "Market");
        app.ledger().recordPayment(id, "200", "Nakit");
        assertBalance(id, "250.75");

        assertThatThrownBy(() -> app.ledger().recordPayment(id, "250,76", null))
                .hasFieldOrPropertyWithValue("code", "PAYMENT_EXCEEDS_DEBT");
        assertThatThrownBy(() -> app.customers().delete(id))
                .hasFieldOrPropertyWithValue("code", "BALANCE_NOT_ZERO");
        assertBalance(id, "250.75");

        app.ledger().recordPayment(id, "250,75", null);
        app.customers().delete(id);

        assertThatThrownBy(() -> app.customers().getAccount(id)).isInstanceOf(NotFoundException.class);
        assertThat(app.ledger().summary().customerCount()).isZero();
    }

    @Test
    @DisplayName("[FR-07][FR-13] limit dolunca veresiye yazılamaz, limit artırılınca yazılır")
    void creditLimitFollowsCustomerUpdate() {
        long id = customer("Mehmet Öztürk", "500");
        app.ledger().recordDebt(id, "500", null);
        assertThatThrownBy(() -> app.ledger().recordDebt(id, "0,01", null))
                .hasFieldOrPropertyWithValue("code", "CREDIT_LIMIT_EXCEEDED");

        app.customers().update(id, "Mehmet Öztürk", "", "", "600");
        app.ledger().recordDebt(id, "100", null);

        assertBalance(id, "600.00");
    }

    @Test
    @DisplayName("[FR-14] tahsilatı alınmış veresiye, ancak tahsilat iptal edildikten sonra iptal edilir")
    void debtIsCancelledAfterItsPayment() {
        long id = customer("Işıl Çelik", "");
        LedgerEntry debt = app.ledger().recordDebt(id, "100", null);
        LedgerEntry payment = app.ledger().recordPayment(id, "40", null);
        assertThatThrownBy(() -> app.ledger().cancel(id, debt.id()))
                .hasFieldOrPropertyWithValue("code", "CANCEL_EXCEEDS_BALANCE");

        app.ledger().cancel(id, payment.id());
        assertBalance(id, "100.00");
        app.ledger().cancel(id, debt.id());

        assertBalance(id, "0.00");
        assertThat(app.ledger().history(id)).hasSize(2).allMatch(LedgerEntry::isCancelled);
    }

    @Test
    @DisplayName("[FR-03][FR-10] liste ve özet gerçek bakiyelerle hesaplanır")
    void listAndSummaryUseRealBalances() {
        long az = customer("Zeynep", "");
        long cok = customer("Burak", "");
        customer("Ahmet", "");
        app.ledger().recordDebt(az, "10", null);
        app.ledger().recordDebt(cok, "300,50", null);

        assertThat(app.customers().listAccounts(null)).extracting(a -> a.customer().fullName())
                .containsExactly("Burak", "Zeynep", "Ahmet");
        assertThat(app.ledger().summary()).isEqualTo(new LedgerSummary(new BigDecimal("310.50"), 2, 3));
    }

    @Test
    @DisplayName("[FR-07] aynı anda gelen veresiyeler toplamda limiti aşamaz")
    void concurrentDebtsCannotExceedLimit() throws Exception {
        long id = customer("Ayşe Yılmaz", "500");

        int saved = runTogether(10, () -> app.ledger().recordDebt(id, "100", null));

        assertThat(saved).isEqualTo(5);
        assertBalance(id, "500.00");
    }

    @Test
    @DisplayName("[FR-19] hatırlatma gönderilir, kaydedilir ve aynı gün yinelenmez")
    void reminderIsSentOncePerDay() throws Exception {
        long id = customer("Ayşe Yılmaz", "");
        app.ledger().recordDebt(id, "250,75", null);
        app.shop().update("Örnek Market", "Ali Demir", "", "");
        app.reminders().updateTemplate("{dükkan}", "{müşteri}: {borç}");
        var draft = app.reminders().draft(id);
        assertThat(draft.body()).isEqualTo("Ayşe Yılmaz: 250,75 ₺");

        int sent = runTogether(5, () -> app.reminders().send(id, draft.subject(), draft.body()));

        assertThat(sent).isEqualTo(1);
        assertThat(mail.sent).containsExactly(draft);
        assertThat(app.reminders().history(id)).hasSize(1);
    }

    @Test
    @DisplayName("[FR-19] mail servisi hata verirse kayıt oluşmaz, düzelince yeniden gönderilebilir")
    void failedReminderCanBeRetried() {
        long id = customer("Ayşe Yılmaz", "");
        app.ledger().recordDebt(id, "10", null);
        app.shop().update("Örnek Market", "Ali Demir", "", "");

        mail.failing = true;
        assertThatThrownBy(() -> app.reminders().send(id, "Konu", "Metin")).isInstanceOf(MailException.class);
        assertThat(app.reminders().history(id)).isEmpty();

        mail.failing = false;
        app.reminders().send(id, "Konu", "Metin");
        assertThat(app.reminders().history(id)).hasSize(1);
    }
}
