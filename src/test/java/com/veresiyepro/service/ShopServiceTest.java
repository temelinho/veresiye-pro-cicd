package com.veresiyepro.service;

import com.veresiyepro.model.ShopProfile;
import com.veresiyepro.repository.ShopProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("ShopService - dükkân bilgileri")
class ShopServiceTest {

    @Mock
    ShopProfileRepository profiles;

    ShopService service;

    @BeforeEach
    void setUp() {
        service = new ShopService(profiles);
    }

    @Test
    @DisplayName("[FR-17] bilgiler düzene sokularak kaydedilir")
    void savesNormalizedProfile() {
        ShopProfile expected = new ShopProfile("Çiğdem Bakkal", "Işıl Ün", "05321112233", "bilgi@ornek.com");

        ShopProfile result = service.update("  Çiğdem   Bakkal ", " Işıl Ün ", "+90 532 111 22 33", " Bilgi@Ornek.COM ");

        assertThat(result).isEqualTo(expected);
        verify(profiles).save(expected);
    }

    @ParameterizedTest(name = "[FR-17] {0} reddedilir")
    @MethodSource("invalidNames")
    void rejectsInvalidNames(String situation, String shopName, String ownerName, String field) {
        assertThatThrownBy(() -> service.update(shopName, ownerName, "", ""))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("field", field);

        verify(profiles, never()).save(any());
    }

    static Stream<Arguments> invalidNames() {
        String tooLong = "x".repeat(101);
        return Stream.of(
                arguments("girilmemiş dükkân adı", null, "Ali Demir", "shopName"),
                arguments("boşluktan oluşan dükkân adı", "   ", "Ali Demir", "shopName"),
                arguments("101 karakterlik dükkân adı", tooLong, "Ali Demir", "shopName"),
                arguments("kontrol karakterli dükkân adı", "Örnek\u0000Market", "Ali Demir", "shopName"),
                arguments("girilmemiş sahip adı", "Örnek Market", null, "ownerName"),
                arguments("boşluktan oluşan sahip adı", "Örnek Market", "   ", "ownerName"),
                arguments("101 karakterlik sahip adı", "Örnek Market", tooLong, "ownerName"),
                arguments("kontrol karakterli sahip adı", "Örnek Market", "Ali\u0000Demir", "ownerName"));
    }

    @Test
    @DisplayName("[FR-17] telefon ve e-posta girilmeden kaydedilebilir")
    void phoneAndEmailAreOptional() {
        service.update("Örnek Market", "Ali Demir", "", "   ");

        verify(profiles).save(new ShopProfile("Örnek Market", "Ali Demir", null, null));
    }

    @Test
    @DisplayName("[FR-17] geçersiz e-posta reddedilir, kayıt değişmez")
    void rejectsInvalidEmail() {
        assertThatThrownBy(() -> service.update("Örnek Market", "Ali Demir", "05321112233", "yanlis-adres"))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("field", "email");

        verify(profiles, never()).save(any());
    }
}
