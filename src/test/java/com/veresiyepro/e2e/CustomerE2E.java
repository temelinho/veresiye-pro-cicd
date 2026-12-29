package com.veresiyepro.e2e;

import com.veresiyepro.e2e.pages.CustomerCardPage;
import com.veresiyepro.e2e.pages.CustomerEditPage;
import com.veresiyepro.e2e.pages.CustomerListPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("E2E: müşteri işlemleri")
class CustomerE2E extends BrowserTest {

    @Test
    @DisplayName("[FR-01] eklenen müşteri listede telefonu, limiti ve sıfır bakiyesiyle görünür")
    void addsCustomer() {
        CustomerListPage home = login().addCustomer("Gülşen Işık", "0533 000 00 01", "gulsen@example.com", "1.500");

        assertThat(home.successMessage()).isEqualTo("Gülşen Işık müşteri olarak eklendi.");
        assertThat(home.rowOf("Gülşen Işık")).contains("Borcu yok", "05330000001", "1.500,00 ₺", "0,00 ₺");
    }

    @Test
    @DisplayName("[FR-02] kullanılan telefonla müşteri eklenmez, yazılanlar formda kalır")
    void rejectsDuplicatePhone() {
        api.createCustomer(Map.of("fullName", "Numara Sahibi", "phone", "05330000002"));

        CustomerListPage home = login().addCustomer("Numara İsteyen", "05330000002", "", "");

        assertThat(home.errorMessage()).isNotBlank();
        assertThat(home.typedName()).isEqualTo("Numara İsteyen");
        assertThat(home.names()).contains("Numara Sahibi").doesNotContain("Numara İsteyen");
    }

    @Test
    @DisplayName("[FR-03] müşteri küçük Türkçe harflerle aranır, sonuç yoksa bilgi verilir")
    void searches() {
        api.createCustomer(Map.of("fullName", "ÇIĞIR Nalbur"));
        api.createCustomer(Map.of("fullName", "Aranmayan Kişi"));
        CustomerListPage home = login();

        assertThat(home.search("çığır").names()).containsExactly("ÇIĞIR Nalbur");
        assertThat(home.search("böyle biri yok").isEmpty()).isTrue();
        assertThat(home.clearSearch().names()).contains("ÇIĞIR Nalbur", "Aranmayan Kişi");
    }

    @Test
    @DisplayName("[FR-13] müşterinin adı, telefonu ve limiti düzenlenir")
    void editsCustomer() {
        api.createCustomer(Map.of("fullName", "Düzenlenecek Müşteri", "phone", "05330000003"));

        CustomerEditPage edit = login().open("Düzenlenecek Müşteri").edit();
        assertThat(edit.currentName()).isEqualTo("Düzenlenecek Müşteri");
        CustomerCardPage card = edit.save("Düzenlenmiş Müşteri", "0533 000 00 04", "750,50");

        assertThat(card.successMessage()).isEqualTo("Müşteri bilgileri güncellendi.");
        assertThat(card.name()).isEqualTo("Düzenlenmiş Müşteri");
        assertThat(card.phone()).isEqualTo("05330000004");
        assertThat(card.remainingLimit()).isEqualTo("750,50 ₺");
    }
}
