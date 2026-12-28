package com.veresiyepro.service;

import com.veresiyepro.model.Customer;
import com.veresiyepro.model.MailMessage;
import com.veresiyepro.model.Reminder;
import com.veresiyepro.model.ReminderTemplate;
import com.veresiyepro.model.ShopProfile;
import com.veresiyepro.repository.CustomerRepository;
import com.veresiyepro.repository.LedgerEntryRepository;
import com.veresiyepro.repository.ReminderRepository;
import com.veresiyepro.repository.ShopProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReminderService - borç hatırlatma kuralları (mail servisi taklit edilir)")
class ReminderServiceTest {

    /** İstanbul saatiyle 28.12.2026 00:30; UTC'de hâlâ bir önceki gündür. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-27T21:30:00Z"), ZoneId.of("Europe/Istanbul"));
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 28, 0, 30);
    private static final ShopProfile SHOP =
            new ShopProfile("Örnek Market", "Ali Demir", null, "market@example.com");

    @Mock
    CustomerRepository customers;
    @Mock
    LedgerEntryRepository entries;
    @Mock
    ShopProfileRepository profiles;
    @Mock
    ReminderRepository reminders;
    @Mock
    MailSender mailSender;

    ReminderService service;

    @BeforeEach
    void setUp() {
        service = new ReminderService(customers, entries, profiles, reminders, mailSender, CLOCK);
    }

    private void givenCustomer(String email, String balance) {
        when(customers.findById(5L)).thenReturn(Optional.of(new Customer(5L, "Ayşe Yılmaz", null, email,
                BigDecimal.ZERO, LocalDateTime.of(2026, 1, 1, 10, 0))));
        when(entries.balanceOf(5L)).thenReturn(new BigDecimal(balance));
    }

    private void givenLastReminderAt(LocalDateTime sentAt) {
        when(reminders.findByCustomerId(5L))
                .thenReturn(List.of(new Reminder(1L, 5L, "ayse@example.com", "Eski", "Eski", sentAt, false)));
    }

    private void verifyNothingSent() {
        verifyNoInteractions(mailSender);
        verify(reminders, never()).save(any());
    }

    @Test
    @DisplayName("[FR-19] taslakta şablonun alanları dolar, mail gönderilmez")
    void draftFillsTemplateWithoutSending() {
        givenCustomer("ayse@example.com", "1250.50");
        when(profiles.find()).thenReturn(Optional.of(SHOP));
        when(reminders.findTemplate()).thenReturn(Optional.of(
                new ReminderTemplate("{dükkan} hesabınız", "Sayın {müşteri}, borcunuz {borç}. {sahip}")));

        MailMessage draft = service.draft(5L);

        assertThat(draft.to()).isEqualTo("ayse@example.com");
        assertThat(draft.subject()).isEqualTo("Örnek Market hesabınız");
        assertThat(draft.body()).isEqualTo("Sayın Ayşe Yılmaz, borcunuz 1.250,50 ₺. Ali Demir");
        verifyNothingSent();
    }

    @Test
    @DisplayName("[FR-19] dükkân sahibinin değiştirdiği metin gönderilir ve kaydedilir")
    void sendsTextEditedByOwner() {
        givenCustomer("ayse@example.com", "250.00");
        when(profiles.find()).thenReturn(Optional.of(SHOP));

        service.send(5L, "Elle yazılan konu", "Elle yazılan metin");

        verify(mailSender).send(new MailMessage("ayse@example.com", "Örnek Market", "market@example.com",
                "Elle yazılan konu", "Elle yazılan metin"));
        ArgumentCaptor<Reminder> saved = ArgumentCaptor.forClass(Reminder.class);
        verify(reminders).save(saved.capture());
        assertThat(saved.getValue()).isEqualTo(new Reminder(null, 5L, "ayse@example.com",
                "Elle yazılan konu", "Elle yazılan metin", NOW, false));
    }

    @Test
    @DisplayName("[FR-19] borcu olmayan müşteriye gönderilmez")
    void rejectsCustomerWithoutDebt() {
        givenCustomer("ayse@example.com", "0.00");

        assertThatThrownBy(() -> service.send(5L, "Konu", "Metin"))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("code", "NO_DEBT");
        verifyNothingSent();
    }

    @Test
    @DisplayName("[FR-19] e-postası olmayan müşteriye gönderilmez")
    void rejectsCustomerWithoutEmail() {
        givenCustomer(null, "250.00");

        assertThatThrownBy(() -> service.send(5L, "Konu", "Metin"))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("code", "NO_EMAIL");
        verifyNothingSent();
    }

    @Test
    @DisplayName("[FR-19] aynı müşteriye aynı gün ikinci kez gönderilmez")
    void rejectsSecondReminderOnSameDay() {
        givenCustomer("ayse@example.com", "250.00");
        givenLastReminderAt(LocalDateTime.of(2026, 12, 28, 0, 0));

        assertThatThrownBy(() -> service.send(5L, "Konu", "Metin"))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("code", "ALREADY_SENT_TODAY");
        verifyNothingSent();
    }

    @Test
    @DisplayName("[FR-19] son hatırlatma dün 23:59'da gönderildiyse bugün yeniden gönderilir")
    void sendsAgainOnNextDay() {
        // Aradan yalnızca 31 dakika geçti: kural 24 saate değil, takvim gününe bakar
        givenCustomer("ayse@example.com", "250.00");
        givenLastReminderAt(LocalDateTime.of(2026, 12, 27, 23, 59));
        when(profiles.find()).thenReturn(Optional.of(SHOP));

        service.send(5L, "Konu", "Metin");

        verify(mailSender).send(any());
        verify(reminders).save(any());
    }

    @Test
    @DisplayName("[FR-19] mail servisi hata verirse gönderildi kaydı oluşmaz")
    void failedSendIsNotRecorded() {
        givenCustomer("ayse@example.com", "250.00");
        when(profiles.find()).thenReturn(Optional.of(SHOP));
        MailException failure = new MailException("Servis yanıt vermedi", null);
        doThrow(failure).when(mailSender).send(any());

        assertThatThrownBy(() -> service.send(5L, "Konu", "Metin")).isSameAs(failure);
        verify(reminders, never()).save(any());
    }

    @Test
    @DisplayName("[FR-19] bilinmeyen alan içeren şablon kaydedilmez")
    void rejectsTemplateWithUnknownField() {
        assertThatThrownBy(() -> service.updateTemplate("Konu", "Borcunuz {tutar}"))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("field", "body")
                .hasMessageContaining("{tutar}");
        verify(reminders, never()).saveTemplate(any());
    }
}
