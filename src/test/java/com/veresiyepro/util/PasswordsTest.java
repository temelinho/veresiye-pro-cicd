package com.veresiyepro.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Passwords - parola özeti")
class PasswordsTest {

    @Test
    @DisplayName("[FR-20] özet parolayı içermez, aynı parola her seferinde farklı özet verir")
    void hashIsSaltedAndHidesPassword() {
        String first = Passwords.hash("gizli-parola");
        String second = Passwords.hash("gizli-parola");

        assertThat(first).doesNotContain("gizli-parola").isNotEqualTo(second);
        assertThat(Passwords.matches("gizli-parola", first)).isTrue();
        assertThat(Passwords.matches("gizli-parola", second)).isTrue();
    }

    @Test
    @DisplayName("[FR-20] yanlış, farklı büyüklükte harfli veya boş parola eşleşmez")
    void rejectsOtherPasswords() {
        String hash = Passwords.hash("Şifre-123");

        assertThat(Passwords.matches("Şifre-123", hash)).isTrue();
        assertThat(Passwords.matches("şifre-123", hash)).isFalse();
        assertThat(Passwords.matches("Şifre-1234", hash)).isFalse();
        assertThat(Passwords.matches("", hash)).isFalse();
    }
}
