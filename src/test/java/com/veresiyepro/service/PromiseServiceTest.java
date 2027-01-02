package com.veresiyepro.service;

import com.veresiyepro.model.Customer;
import com.veresiyepro.model.PaymentPromise;
import com.veresiyepro.model.PromiseStatus;
import com.veresiyepro.repository.CustomerRepository;
import com.veresiyepro.repository.LedgerEntryRepository;
import com.veresiyepro.repository.PromiseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("PromiseService - ödeme sözü kuralları (mock repository)")
class PromiseServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2027-01-02T09:30:00Z"), ZoneId.of("Europe/Istanbul"));
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 2);
    private static final PaymentPromise OPEN = new PaymentPromise(5L, 1, "Müşteri", TODAY, new BigDecimal("50.00"),
            PromiseStatus.OPEN, LocalDateTime.now(CLOCK), false);

    @Mock
    CustomerRepository customers;
    @Mock
    LedgerEntryRepository entries;
    @Mock
    PromiseRepository promises;

    PromiseService service;

    @BeforeEach
    void setUp() {
        service = new PromiseService(customers, entries, promises, CLOCK);
        lenient().when(customers.findById(1)).thenReturn(Optional.of(
                new Customer(1L, "Müşteri", null, null, BigDecimal.ZERO, LocalDateTime.now(CLOCK))));
        lenient().when(entries.balanceOf(1)).thenReturn(new BigDecimal("100.00"));
        lenient().when(promises.save(any())).thenReturn(5L);
        lenient().when(promises.findById(5, TODAY)).thenReturn(Optional.of(OPEN));
    }

    private void assertRefused(String code, String amount) {
        assertThatThrownBy(() -> service.promise(1, "2027-01-15", amount))
                .isInstanceOf(BusinessRuleException.class).hasFieldOrPropertyWithValue("code", code);
        verify(promises, never()).save(any());
    }

    @Test
    @DisplayName("[FR-23] söz, gün ve borcun tamamına kadar tutarla açık olarak kaydedilir")
    void savesPromise() {
        service.promise(1, " 2027-01-15 ", "100");

        ArgumentCaptor<PaymentPromise> saved = ArgumentCaptor.forClass(PaymentPromise.class);
        verify(promises).save(saved.capture());
        assertThat(saved.getValue().customerId()).isEqualTo(1);
        assertThat(saved.getValue().dueDate()).isEqualTo(LocalDate.of(2027, 1, 15));
        assertThat(saved.getValue().amount()).isEqualByComparingTo("100");
        assertThat(saved.getValue().status()).isEqualTo(PromiseStatus.OPEN);
        assertThat(saved.getValue().createdAt()).isEqualTo(LocalDateTime.of(2027, 1, 2, 12, 30));
    }

    @Test
    @DisplayName("[FR-23] borcu olmayandan söz alınmaz")
    void noDebt() {
        when(entries.balanceOf(1)).thenReturn(new BigDecimal("0.00"));

        assertRefused("NO_DEBT", "10");
    }

    @Test
    @DisplayName("[FR-23] söz borçtan bir kuruş fazla olamaz")
    void exceedsDebt() {
        assertRefused("PROMISE_EXCEEDS_DEBT", "100,01");
    }

    @Test
    @DisplayName("[FR-23] açık söz varken ikincisi alınmaz, söz kapanınca alınır")
    void singleOpenPromise() {
        when(promises.findByCustomerId(1, TODAY)).thenReturn(List.of(OPEN));
        assertRefused("OPEN_PROMISE_EXISTS", "10");

        when(promises.findByCustomerId(1, TODAY)).thenReturn(List.of(OPEN.withStatus(PromiseStatus.KEPT)));
        service.promise(1, "2027-01-15", "10");
        verify(promises).save(any());
    }

    @ParameterizedTest(name = "[FR-23] kabul edilen gün: {0}")
    @ValueSource(strings = {"2027-01-02", "2028-01-02"})
    void acceptedDates(String date) {
        assertThat(service.promise(1, date, "10")).isNotNull();
    }

    @ParameterizedTest(name = "[FR-23] reddedilen gün: \"{0}\"")
    @NullSource
    @ValueSource(strings = {"", "2027-01-01", "2028-01-03", "2027-02-30", "15.01.2027"})
    void rejectedDates(String date) {
        assertThatThrownBy(() -> service.promise(1, date, "10"))
                .isInstanceOf(ValidationException.class).hasFieldOrPropertyWithValue("field", "dueDate");
    }

    @ParameterizedTest(name = "[FR-23] reddedilen tutar: \"{0}\"")
    @NullSource
    @ValueSource(strings = {"", "0", "-1", "abc"})
    void rejectedAmounts(String amount) {
        assertThatThrownBy(() -> service.promise(1, "2027-01-15", amount))
                .isInstanceOf(ValidationException.class).hasFieldOrPropertyWithValue("field", "amount");
    }

    @ParameterizedTest(name = "[FR-23] söz {0} olarak kapatılır")
    @ValueSource(strings = {"KEPT", "CANCELLED"})
    void closes(String status) {
        when(promises.close(5, PromiseStatus.valueOf(status))).thenReturn(true);

        assertThat(service.close(5, status).status().name()).isEqualTo(status);
    }

    @Test
    @DisplayName("[FR-23] kapanmış söz yeniden kapatılamaz")
    void alreadyClosed() {
        when(promises.close(5, PromiseStatus.KEPT)).thenReturn(false);

        assertThatThrownBy(() -> service.close(5, "KEPT")).hasFieldOrPropertyWithValue("code", "PROMISE_CLOSED");
    }

    @Test
    @DisplayName("[FR-23] geçersiz sonuç, olmayan söz ve olmayan müşteri reddedilir")
    void invalidRequests() {
        assertThatThrownBy(() -> service.close(5, "OPEN")).hasFieldOrPropertyWithValue("field", "status");
        assertThatThrownBy(() -> service.close(5, null)).hasFieldOrPropertyWithValue("field", "status");
        assertThatThrownBy(() -> service.close(9, "KEPT")).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.promise(9, "2027-01-15", "10")).isInstanceOf(NotFoundException.class);
        verify(promises, never()).close(anyLong(), any());
    }
}
