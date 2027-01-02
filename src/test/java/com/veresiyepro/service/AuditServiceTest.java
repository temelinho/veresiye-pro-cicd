package com.veresiyepro.service;

import com.veresiyepro.model.AuditRecord;
import com.veresiyepro.model.LoginRecord;
import com.veresiyepro.model.Permission;
import com.veresiyepro.model.Role;
import com.veresiyepro.model.User;
import com.veresiyepro.repository.AuditRepository;
import com.veresiyepro.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuditService - işlem ve giriş kaydı (mock repository)")
class AuditServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2027-01-02T09:30:00Z"), ZoneId.of("Europe/Istanbul"));
    private static final LocalDateTime NOW = LocalDateTime.now(CLOCK);
    private static final User USER =
            new User(1L, "kasa1", "özet", "Kasa", new Role("CASHIER", "Kasiyer", Set.of()), true, NOW);

    @Mock
    AuditRepository audit;
    @Mock
    UserRepository users;

    AuditService service;

    @BeforeEach
    void setUp() {
        service = new AuditService(audit, users, CLOCK);
    }

    @Test
    @DisplayName("[FR-24] işlem; yapan, tür, istek, sonuç ve zamanla kaydedilir")
    void recordsAction() {
        service.recordAction(USER, Permission.ENTRY_ADD, "POST /customers/entries", "Veresiye yazıldı");

        verify(audit).save(new AuditRecord(null, "kasa1", Permission.ENTRY_ADD, "POST /customers/entries",
                "Veresiye yazıldı", NOW));
    }

    @Test
    @DisplayName("[FR-24] uzun metinler 300 karaktere kısaltılır, boş sonuç boş kalır")
    void shortensLongTexts() {
        service.recordAction(USER, Permission.ENTRY_ADD, "x".repeat(301), null);

        ArgumentCaptor<AuditRecord> saved = ArgumentCaptor.forClass(AuditRecord.class);
        verify(audit).save(saved.capture());
        assertThat(saved.getValue().request()).hasSize(300).endsWith("…");
        assertThat(saved.getValue().detail()).isNull();
    }

    @Test
    @DisplayName("[FR-24] kayıtlı kullanıcının giriş denemesi adıyla yazılır")
    void recordsKnownUser() {
        when(users.findByUsername("kasa1")).thenReturn(Optional.of(USER));

        service.recordLogin("kasa1", false, false);

        verify(audit).save(new LoginRecord(null, "kasa1", false, false, NOW));
    }

    @Test
    @DisplayName("[FR-24] kullanıcı adı yerine yazılmış parola kayda geçmez")
    void hidesUnknownUsername() {
        when(users.findByUsername("yanlislikla-parolam")).thenReturn(Optional.empty());

        service.recordLogin("yanlislikla-parolam", true, false);

        verify(audit).save(new LoginRecord(null, null, true, false, NOW));
    }

    @Test
    @DisplayName("[FR-24] kayıt yazılamazsa kullanıcının işlemi bozulmaz")
    void failureDoesNotBreakUserAction() {
        doThrow(new IllegalStateException("veritabanı yok")).when(audit).save(any(AuditRecord.class));
        doThrow(new IllegalStateException("veritabanı yok")).when(audit).save(any(LoginRecord.class));

        assertThatCode(() -> {
            service.recordAction(USER, Permission.SHOP_EDIT, "PUT /api/shop", null);
            service.recordLogin(null, true, false);
        }).doesNotThrowAnyException();
    }
}
