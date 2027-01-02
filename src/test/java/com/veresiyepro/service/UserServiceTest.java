package com.veresiyepro.service;

import com.veresiyepro.model.Permission;
import com.veresiyepro.model.Role;
import com.veresiyepro.model.User;
import com.veresiyepro.repository.UserRepository;
import com.veresiyepro.util.Passwords;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserService - kullanıcı ve rol kuralları (mock repository)")
class UserServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2027-01-02T09:30:00Z"), ZoneId.of("Europe/Istanbul"));
    private static final Role ADMIN = new Role("ADMIN", "Yönetici", Set.of(Permission.values()));
    private static final Role CASHIER = new Role("CASHIER", "Kasiyer", Set.of(Permission.ENTRY_ADD));
    private static final String PASSWORD = "dogru-parola";
    private static final String HASH = Passwords.hash(PASSWORD);

    @Mock
    UserRepository users;

    UserService service;

    @BeforeEach
    void setUp() {
        service = new UserService(users, CLOCK);
        lenient().when(users.findRoles()).thenReturn(List.of(ADMIN, CASHIER));
    }

    private static User user(long id, String username, Role role, boolean active) {
        return new User(id, username, HASH, "Ad Soyad", role, active, LocalDateTime.now(CLOCK));
    }

    private User updated() {
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).update(saved.capture());
        return saved.getValue();
    }

    @Test
    @DisplayName("[FR-20] kullanıcı yalnızca rolündeki yetkilere sahiptir")
    void permissionsComeFromRole() {
        User cashier = user(1, "kasa", CASHIER, true);

        assertThat(cashier.can(Permission.ENTRY_ADD)).isTrue();
        assertThat(cashier.can(Permission.ENTRY_CANCEL)).isFalse();
        assertThat(cashier.can("USER_MANAGE")).isFalse();
    }

    @Test
    @DisplayName("[FR-20] kullanıcı metne çevrilince parola özeti görünmez")
    void toStringHidesHash() {
        assertThat(user(1, "kasa", CASHIER, true).toString()).contains("kasa").doesNotContain(HASH);
    }

    @Nested
    @DisplayName("Giriş")
    class Login {

        @Test
        @DisplayName("[FR-20] doğru parola kullanıcıyı döner, yanlış parola dönmez")
        void checksPassword() {
            User cashier = user(1, "kasa", CASHIER, true);
            when(users.findByUsername("kasa")).thenReturn(Optional.of(cashier));

            assertThat(service.authenticate("kasa", PASSWORD)).contains(cashier);
            assertThat(service.authenticate("kasa", "yanlis-parola")).isEmpty();
        }

        @Test
        @DisplayName("[FR-20] kapatılmış hesap doğru parolayla da giremez")
        void inactiveUserCannotLogin() {
            when(users.findByUsername("kasa")).thenReturn(Optional.of(user(1, "kasa", CASHIER, false)));

            assertThat(service.authenticate("kasa", PASSWORD)).isEmpty();
            assertThat(service.findActive("kasa")).isEmpty();
        }

        @Test
        @DisplayName("[FR-20] olmayan kullanıcı ve eksik bilgi giriş sağlamaz")
        void unknownOrMissing() {
            when(users.findByUsername("yok")).thenReturn(Optional.empty());

            assertThat(service.authenticate("yok", PASSWORD)).isEmpty();
            assertThat(service.authenticate(null, PASSWORD)).isEmpty();
            assertThat(service.authenticate("kasa", null)).isEmpty();
        }
    }

    @Nested
    @DisplayName("Ekleme")
    class Create {

        @Test
        @DisplayName("[FR-20] kullanıcı adı küçültülür, parola özetlenir, hesap etkin açılır")
        void createsUser() {
            when(users.findByUsername("kasa.1")).thenReturn(Optional.empty());
            when(users.save(any())).thenAnswer(inv -> inv.<User>getArgument(0).withId(7));

            User created = service.create("  KASA.1 ", " Veli   Kaya ", PASSWORD, "CASHIER");

            assertThat(created.id()).isEqualTo(7L);
            assertThat(created.username()).isEqualTo("kasa.1");
            assertThat(created.fullName()).isEqualTo("Veli Kaya");
            assertThat(created.role()).isEqualTo(CASHIER);
            assertThat(created.active()).isTrue();
            assertThat(created.createdAt()).isEqualTo(LocalDateTime.of(2027, 1, 2, 12, 30));
            assertThat(created.passwordHash()).doesNotContain(PASSWORD);
            assertThat(Passwords.matches(PASSWORD, created.passwordHash())).isTrue();
        }

        @Test
        @DisplayName("[FR-20] kullanılan kullanıcı adı ikinci kez eklenemez")
        void duplicateUsername() {
            when(users.findByUsername("kasa")).thenReturn(Optional.of(user(1, "kasa", CASHIER, true)));

            assertThatThrownBy(() -> service.create("Kasa", "Veli", PASSWORD, "CASHIER"))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasFieldOrPropertyWithValue("code", "DUPLICATE_USERNAME");
            verify(users, never()).save(any());
        }

        @ParameterizedTest(name = "[FR-20] geçersiz kullanıcı adı: \"{0}\"")
        @NullSource
        @ValueSource(strings = {"", "ab", "ayşe", "iki kelime", ".nokta", "a@b.com",
                "abcdefghijklmnopqrstuvwxyzabcdefghijklmnopqrstuvwxy"})
        void invalidUsername(String username) {
            assertInvalid("username", username, "Veli", PASSWORD, "CASHIER");
        }

        @ParameterizedTest(name = "[FR-20] geçersiz parola: \"{0}\"")
        @NullSource
        @ValueSource(strings = {"", "1234567", "          "})
        void invalidPassword(String password) {
            assertInvalid("password", "kasa", "Veli", password, "CASHIER");
        }

        @Test
        @DisplayName("[FR-20] parola 8-100 karakter olabilir, 101 karakter reddedilir")
        void passwordLengthLimits() {
            when(users.save(any())).thenAnswer(inv -> inv.getArgument(0));

            assertThat(service.create("kasa1", "Veli", "12345678", "CASHIER")).isNotNull();
            assertThat(service.create("kasa2", "Veli", "x".repeat(100), "CASHIER")).isNotNull();
            assertInvalid("password", "kasa3", "Veli", "x".repeat(101), "CASHIER");
        }

        @Test
        @DisplayName("[FR-20] boş, çok uzun veya denetim karakterli ad soyad reddedilir")
        void invalidName() {
            assertInvalid("fullName", "kasa", " ", PASSWORD, "CASHIER");
            assertInvalid("fullName", "kasa", "x".repeat(101), PASSWORD, "CASHIER");
            assertInvalid("fullName", "kasa", "Ve\u0000li", PASSWORD, "CASHIER");
        }

        @ParameterizedTest(name = "[FR-20] geçersiz rol: \"{0}\"")
        @NullSource
        @ValueSource(strings = {"", "PATRON", "admin"})
        void invalidRole(String role) {
            assertInvalid("role", "kasa", "Veli", PASSWORD, role);
        }

        private void assertInvalid(String field, String username, String name, String password, String role) {
            assertThatThrownBy(() -> service.create(username, name, password, role))
                    .isInstanceOf(ValidationException.class)
                    .hasFieldOrPropertyWithValue("field", field);
        }
    }

    @Nested
    @DisplayName("Değiştirme")
    class Update {

        private final User admin = user(1, "yonetici", ADMIN, true);

        @Test
        @DisplayName("[FR-20] yönetici başkasının adını, rolünü, etkinliğini değiştirir; boş parola eskisini korur")
        void updatesOtherUser() {
            when(users.findById(2)).thenReturn(Optional.of(user(2, "kasa", CASHIER, true)));

            service.update(admin, 2, "Yeni Ad", "ADMIN", false, "");

            User saved = updated();
            assertThat(saved.username()).isEqualTo("kasa");
            assertThat(saved.fullName()).isEqualTo("Yeni Ad");
            assertThat(saved.role()).isEqualTo(ADMIN);
            assertThat(saved.active()).isFalse();
            assertThat(saved.passwordHash()).isEqualTo(HASH);
        }

        @Test
        @DisplayName("[FR-20] yeni parola verilirse eskisi geçersiz olur")
        void changesPassword() {
            when(users.findById(2)).thenReturn(Optional.of(user(2, "kasa", CASHIER, true)));

            service.update(admin, 2, "Veli", "CASHIER", true, "yepyeni-parola");

            String hash = updated().passwordHash();
            assertThat(Passwords.matches("yepyeni-parola", hash)).isTrue();
            assertThat(Passwords.matches(PASSWORD, hash)).isFalse();
        }

        @Test
        @DisplayName("[FR-20] yönetici kendi rolünü değiştiremez ve kendi hesabını kapatamaz, adını değiştirebilir")
        void protectsOwnAccount() {
            when(users.findById(1)).thenReturn(Optional.of(admin));

            assertThatThrownBy(() -> service.update(admin, 1, "Ad", "CASHIER", true, null))
                    .hasFieldOrPropertyWithValue("code", "OWN_ACCOUNT");
            assertThatThrownBy(() -> service.update(admin, 1, "Ad", "ADMIN", false, null))
                    .hasFieldOrPropertyWithValue("code", "OWN_ACCOUNT");
            verify(users, never()).update(any());

            service.update(admin, 1, "Yeni Ad", "ADMIN", true, null);
            assertThat(updated().fullName()).isEqualTo("Yeni Ad");
        }

        @Test
        @DisplayName("[FR-20] olmayan kullanıcı değiştirilemez")
        void unknownUser() {
            when(users.findById(9)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(admin, 9, "Ad", "ADMIN", true, null))
                    .isInstanceOf(NotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Ayarlardaki yönetici hesabı")
    class EnsureAdmin {

        @Test
        @DisplayName("[FR-20] hesap yoksa yönetici olarak açılır")
        void createsAdmin() {
            when(users.findByUsername("esnaf")).thenReturn(Optional.empty());

            service.ensureAdmin("esnaf", PASSWORD);

            ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
            verify(users).save(saved.capture());
            assertThat(saved.getValue().role()).isEqualTo(ADMIN);
            assertThat(saved.getValue().active()).isTrue();
        }

        @Test
        @DisplayName("[FR-20] kapatılmış ve rolü düşürülmüş hesap yeniden etkin yönetici olur, yeni parola geçer")
        void restoresAdmin() {
            when(users.findByUsername("esnaf")).thenReturn(Optional.of(user(1, "esnaf", CASHIER, false)));

            service.ensureAdmin("esnaf", "ayarlardaki-yeni-parola");

            User saved = updated();
            assertThat(saved.role()).isEqualTo(ADMIN);
            assertThat(saved.active()).isTrue();
            assertThat(Passwords.matches("ayarlardaki-yeni-parola", saved.passwordHash())).isTrue();
        }
    }
}
