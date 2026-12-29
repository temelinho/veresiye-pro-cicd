package com.veresiyepro.service;

import com.veresiyepro.model.Customer;
import com.veresiyepro.model.EntryType;
import com.veresiyepro.model.LedgerEntry;
import com.veresiyepro.model.LedgerSummary;
import com.veresiyepro.repository.CustomerRepository;
import com.veresiyepro.repository.LedgerEntryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("LedgerService - veresiye ve tahsilat kuralları (mock repository)")
class LedgerServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-17T09:30:00Z"), ZoneId.of("Europe/Istanbul"));
    private static final long ID = 1L;

    @Mock
    CustomerRepository customers;
    @Mock
    LedgerEntryRepository entries;

    LedgerService service;

    @BeforeEach
    void setUp() {
        service = new LedgerService(customers, entries, CLOCK);
    }

    private void givenCustomer(String creditLimit, String balance) {
        when(customers.findById(ID)).thenReturn(Optional.of(
                new Customer(ID, "Test Müşteri", null, null, new BigDecimal(creditLimit), LocalDateTime.now(CLOCK))));
        if (balance != null) {
            when(entries.balanceOf(ID)).thenReturn(new BigDecimal(balance));
        }
    }

    private void saveReturnsWithId() {
        when(entries.save(any())).thenAnswer(inv -> inv.<LedgerEntry>getArgument(0).withId(42));
    }

    @Nested
    @DisplayName("Veresiye yazma")
    class Debt {

        @Test
        @DisplayName("[FR-04] borç hareketini tutar, açıklama ve zamanla kaydeder")
        void recordsDebt() {
            givenCustomer("0", "0.00");
            saveReturnsWithId();

            LedgerEntry entry = service.recordDebt(ID, "1.250,50", "  2 ekmek, 1 süt  ");

            ArgumentCaptor<LedgerEntry> saved = ArgumentCaptor.forClass(LedgerEntry.class);
            verify(entries).save(saved.capture());
            assertThat(saved.getValue().type()).isEqualTo(EntryType.DEBT);
            assertThat(saved.getValue().amount()).isEqualByComparingTo("1250.50");
            assertThat(saved.getValue().description()).isEqualTo("2 ekmek, 1 süt");
            assertThat(saved.getValue().createdAt()).isEqualTo(LocalDateTime.of(2026, 12, 17, 12, 30));
            assertThat(entry.id()).isEqualTo(42L);
        }

        @Test
        @DisplayName("[FR-04] boş açıklama null olarak saklanır")
        void blankDescriptionIsNull() {
            givenCustomer("0", "0.00");
            saveReturnsWithId();

            assertThat(service.recordDebt(ID, "10", "   ").description()).isNull();
        }

        @Test
        @DisplayName("[FR-04] 200 karakterden uzun açıklama reddedilir")
        void tooLongDescription() {
            givenCustomer("0", null);

            assertThatThrownBy(() -> service.recordDebt(ID, "10", "x".repeat(201)))
                    .isInstanceOf(ValidationException.class)
                    .hasFieldOrPropertyWithValue("field", "description");
            verify(entries, never()).save(any());
        }

        @ParameterizedTest(name = "[FR-04] açıklama içinde kontrol karakteri reddedilir: kod {0}")
        @ValueSource(ints = {0, 7, 27, 127})
        void rejectsControlCharactersInDescription(int code) {
            givenCustomer("0", null);

            assertThatThrownBy(() -> service.recordDebt(ID, "10", "2 ekmek" + (char) code + "1 süt"))
                    .isInstanceOf(ValidationException.class)
                    .hasFieldOrPropertyWithValue("field", "description");
            verify(entries, never()).save(any());
        }

        @ParameterizedTest(name = "[FR-07] limit 1000, borç {0}, yeni veresiye {1} -> izin={2}")
        @CsvSource({
                "900.00, 100,    true",
                "900.00, 100.01, false",
                "0.00,   1000,   true",
                "0.00,   1000.01, false",
                "1000.00, 0.01,  false"
        })
        void creditLimitBoundaries(String balance, String amount, boolean allowed) {
            givenCustomer("1000", balance);
            if (allowed) {
                saveReturnsWithId();
                assertThat(service.recordDebt(ID, amount, null)).isNotNull();
            } else {
                assertThatThrownBy(() -> service.recordDebt(ID, amount, null))
                        .isInstanceOf(BusinessRuleException.class)
                        .hasFieldOrPropertyWithValue("code", "CREDIT_LIMIT_EXCEEDED");
                verify(entries, never()).save(any());
            }
        }

        @Test
        @DisplayName("[FR-07] limit 0 ise limitsiz veresiye yazılabilir")
        void zeroLimitMeansUnlimited() {
            givenCustomer("0", "999000.00");
            saveReturnsWithId();

            assertThat(service.recordDebt(ID, "1000000", null).amount()).isEqualByComparingTo("1000000");
        }

        @Test
        @DisplayName("[FR-04] olmayan müşteriye veresiye yazılamaz")
        void unknownCustomer() {
            when(customers.findById(ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.recordDebt(ID, "10", null)).isInstanceOf(NotFoundException.class);
            verifyNoInteractions(entries);
        }
    }

    @Nested
    @DisplayName("Tahsilat")
    class Payment {

        @Test
        @DisplayName("[FR-05] borcun tamamı tahsil edilebilir")
        void paymentEqualToDebt() {
            givenCustomer("0", "250.00");
            saveReturnsWithId();

            LedgerEntry entry = service.recordPayment(ID, "250", "Nakit");

            assertThat(entry.type()).isEqualTo(EntryType.PAYMENT);
            assertThat(entry.signedAmount()).isEqualByComparingTo("-250");
        }

        @Test
        @DisplayName("[FR-05] borçtan fazla tahsilat yapılamaz")
        void paymentExceedsDebt() {
            givenCustomer("0", "250.00");

            assertThatThrownBy(() -> service.recordPayment(ID, "250,01", null))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasFieldOrPropertyWithValue("code", "PAYMENT_EXCEEDS_DEBT")
                    .hasMessageContaining("250,00");
            verify(entries, never()).save(any());
        }

        @Test
        @DisplayName("[FR-05] borcu olmayan müşteriden tahsilat alınamaz")
        void noDebt() {
            givenCustomer("0", "0.00");

            assertThatThrownBy(() -> service.recordPayment(ID, "1", null))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasFieldOrPropertyWithValue("code", "NO_DEBT");
        }
    }

    @Nested
    @DisplayName("Hareket iptali")
    class Cancel {

        private static final long ENTRY_ID = 7L;
        private static final LocalDateTime CREATED = LocalDateTime.of(2026, 12, 10, 10, 0);
        private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 17, 12, 30);

        private LedgerEntry givenEntry(long customerId, EntryType type, String amount) {
            LedgerEntry entry = new LedgerEntry(ENTRY_ID, customerId, type, new BigDecimal(amount), "Not", CREATED);
            when(entries.findById(ENTRY_ID)).thenReturn(Optional.of(entry));
            return entry;
        }

        private void verifyNothingCancelled() {
            verify(entries, never()).cancel(anyLong(), any());
        }

        @Test
        @DisplayName("[FR-14] tahsilat iptal edilir ve iptal zamanı kaydedilir")
        void cancelsPayment() {
            givenCustomer("0", null);
            LedgerEntry payment = givenEntry(ID, EntryType.PAYMENT, "100.00");

            LedgerEntry cancelled = service.cancel(ID, ENTRY_ID);

            verify(entries).cancel(ENTRY_ID, NOW);
            // İptal zamanı dışında hareketin hiçbir bilgisi değişmez
            assertThat(cancelled).isEqualTo(payment.cancelledAt(NOW));
        }

        @Test
        @DisplayName("[FR-14] tutarı bakiyeye eşit olan veresiye iptal edilebilir")
        void cancelsDebtEqualToBalance() {
            givenCustomer("0", "100.00");
            givenEntry(ID, EntryType.DEBT, "100.00");

            assertThat(service.cancel(ID, ENTRY_ID).isCancelled()).isTrue();
            verify(entries).cancel(ENTRY_ID, NOW);
        }

        @Test
        @DisplayName("[FR-14] tutarı bakiyeyi 1 kuruş aşan veresiye iptal edilemez")
        void rejectsDebtGreaterThanBalance() {
            givenCustomer("0", "99.99");
            givenEntry(ID, EntryType.DEBT, "100.00");

            assertThatThrownBy(() -> service.cancel(ID, ENTRY_ID))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasFieldOrPropertyWithValue("code", "CANCEL_EXCEEDS_BALANCE");
            verifyNothingCancelled();
        }

        @Test
        @DisplayName("[FR-14] iptal edilmiş hareket yeniden iptal edilemez")
        void rejectsAlreadyCancelledEntry() {
            givenCustomer("0", null);
            LedgerEntry cancelled = new LedgerEntry(ENTRY_ID, ID, EntryType.PAYMENT, BigDecimal.TEN, null, CREATED)
                    .cancelledAt(CREATED.plusDays(1));
            when(entries.findById(ENTRY_ID)).thenReturn(Optional.of(cancelled));

            assertThatThrownBy(() -> service.cancel(ID, ENTRY_ID))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasFieldOrPropertyWithValue("code", "ALREADY_CANCELLED");
            verifyNothingCancelled();
        }

        @Test
        @DisplayName("[FR-14] başka müşterinin hareketi iptal edilemez")
        void rejectsEntryOfAnotherCustomer() {
            givenCustomer("0", null);
            givenEntry(2L, EntryType.PAYMENT, "100.00");

            assertThatThrownBy(() -> service.cancel(ID, ENTRY_ID)).isInstanceOf(NotFoundException.class);
            verifyNothingCancelled();
        }
    }

    @Nested
    @DisplayName("Hareket türü")
    class Type {

        @Test
        @DisplayName("[FR-04] tür büyük/küçük harf duyarsız çözülür")
        void caseInsensitiveType() {
            givenCustomer("0", "100.00");
            saveReturnsWithId();

            assertThat(service.record(ID, " payment ", "50", null).type()).isEqualTo(EntryType.PAYMENT);
        }

        @ParameterizedTest(name = "[FR-04] geçersiz tür: \"{0}\"")
        @NullAndEmptySource
        @ValueSource(strings = {"GIFT", "borç", "1"})
        void invalidType(String type) {
            assertThatThrownBy(() -> service.record(ID, type, "10", null))
                    .isInstanceOf(ValidationException.class)
                    .hasFieldOrPropertyWithValue("field", "type");
            verifyNoInteractions(customers, entries);
        }
    }

    @Test
    @DisplayName("[FR-10] özet yalnızca pozitif bakiyeleri toplar")
    void summary() {
        when(entries.allBalances()).thenReturn(Map.of(
                1L, new BigDecimal("100.00"),
                2L, new BigDecimal("0.00"),
                3L, new BigDecimal("250.50")));
        when(customers.findAll()).thenReturn(Collections.nCopies(4, null));

        LedgerSummary summary = service.summary();

        assertThat(summary.totalReceivable()).isEqualByComparingTo("350.50");
        assertThat(summary.debtorCount()).isEqualTo(2);
        assertThat(summary.customerCount()).isEqualTo(4);
    }

    @Test
    @DisplayName("[FR-09] hareket geçmişi repository sırasıyla döner")
    void history() {
        givenCustomer("0", null);
        List<LedgerEntry> list = List.of(
                new LedgerEntry(2L, ID, EntryType.PAYMENT, BigDecimal.ONE, null, LocalDateTime.now(CLOCK)),
                new LedgerEntry(1L, ID, EntryType.DEBT, BigDecimal.TEN, null, LocalDateTime.now(CLOCK)));
        when(entries.findByCustomerId(ID)).thenReturn(list);

        assertThat(service.history(ID)).containsExactlyElementsOf(list);
    }
}
