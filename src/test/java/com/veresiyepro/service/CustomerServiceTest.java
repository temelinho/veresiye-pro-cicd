package com.veresiyepro.service;

import com.veresiyepro.model.Customer;
import com.veresiyepro.model.CustomerAccount;
import com.veresiyepro.repository.CustomerRepository;
import com.veresiyepro.repository.LedgerEntryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("CustomerService - müşteri iş kuralları (mock repository)")
class CustomerServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-17T09:00:00Z"), ZoneId.of("Europe/Istanbul"));

    @Mock
    CustomerRepository customers;
    @Mock
    LedgerEntryRepository entries;

    CustomerService service;

    @BeforeEach
    void setUp() {
        service = new CustomerService(customers, entries, CLOCK);
    }

    private static Customer customer(long id, String name, String phone, String limit) {
        return new Customer(id, name, phone, null, new BigDecimal(limit), LocalDateTime.of(2026, 1, 1, 10, 0));
    }

    private static Customer customerWithEmail(long id, String email) {
        return new Customer(id, "Ayşe Yılmaz", null, email, BigDecimal.ZERO, LocalDateTime.of(2026, 1, 1, 10, 0));
    }

    @Test
    @DisplayName("[FR-01] müşteriyi normalleştirilmiş ad, telefon ve limitle kaydeder")
    void registersNormalizedCustomer() {
        when(customers.findByPhone("05321112233")).thenReturn(Optional.empty());
        when(customers.save(any())).thenAnswer(inv -> inv.<Customer>getArgument(0).withId(7));

        CustomerAccount account = service.register("  Ayşe   Yılmaz ", "+90 532 111 22 33", "", "1.500");

        ArgumentCaptor<Customer> saved = ArgumentCaptor.forClass(Customer.class);
        verify(customers).save(saved.capture());
        assertThat(saved.getValue().fullName()).isEqualTo("Ayşe Yılmaz");
        assertThat(saved.getValue().phone()).isEqualTo("05321112233");
        assertThat(saved.getValue().creditLimit()).isEqualByComparingTo("1500");
        assertThat(saved.getValue().createdAt()).isEqualTo(LocalDateTime.of(2026, 12, 17, 12, 0));
        assertThat(account.customer().id()).isEqualTo(7L);
        assertThat(account.balance()).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("[FR-01] telefon girilmezse tekrar kontrolü yapılmadan kaydeder")
    void registersWithoutPhone() {
        when(customers.save(any())).thenAnswer(inv -> inv.<Customer>getArgument(0).withId(1));

        CustomerAccount account = service.register("Ali Veli", "", "", null);

        assertThat(account.customer().phone()).isNull();
        assertThat(account.customer().hasCreditLimit()).isFalse();
        verify(customers, never()).findByPhone(anyString());
    }

    @Test
    @DisplayName("[FR-02] aynı telefonla ikinci müşteri kaydedilemez")
    void rejectsDuplicatePhone() {
        when(customers.findByPhone("05321112233"))
                .thenReturn(Optional.of(customer(3, "Eski Müşteri", "05321112233", "0")));

        assertThatThrownBy(() -> service.register("Yeni Müşteri", "0532 111 22 33", "", ""))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("code", "DUPLICATE_PHONE");
        verify(customers, never()).save(any());
    }

    @Test
    @DisplayName("[FR-01] geçersiz girdide repository'e hiç dokunulmaz")
    void invalidInputDoesNotTouchRepository() {
        assertThatThrownBy(() -> service.register("X", "05321112233", "", ""))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("field", "fullName");
        assertThatThrownBy(() -> service.register("Ali Veli", "05321112233", "", "-10"))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("field", "creditLimit");
        verifyNoInteractions(customers);
    }

    @Test
    @DisplayName("[FR-03] liste önce bakiyeye (azalan) sonra ada göre sıralanır")
    void listsSortedByBalanceThenName() {
        when(customers.findAll()).thenReturn(List.of(
                customer(1, "Zeynep", null, "0"),
                customer(2, "Ahmet", null, "0"),
                customer(3, "Çağla", null, "0"),
                customer(4, "Burak", null, "0")));
        when(entries.allBalances()).thenReturn(Map.of(1L, new BigDecimal("50.00"), 3L, new BigDecimal("300.00")));

        List<String> names = service.listAccounts(null).stream().map(a -> a.customer().fullName()).toList();

        assertThat(names).containsExactly("Çağla", "Zeynep", "Ahmet", "Burak");
    }

    @Test
    @DisplayName("[FR-03] Türkçe harf duyarsız ad araması ve telefon araması")
    void searchesByNameAndPhone() {
        when(customers.findAll()).thenReturn(List.of(
                customer(1, "IŞIK Bakkal", "05551112233", "0"),
                customer(2, "Ilgaz Market", "05329998877", "0")));
        when(entries.allBalances()).thenReturn(Map.of());

        assertThat(service.listAccounts("ışık")).extracting(a -> a.customer().id()).containsExactly(1L);
        assertThat(service.listAccounts("0532 999")).extracting(a -> a.customer().id()).containsExactly(2L);
        assertThat(service.listAccounts("yok")).isEmpty();
    }

    @Test
    @DisplayName("[FR-08] bakiyesi sıfır olmayan müşteri silinemez")
    void cannotDeleteCustomerWithBalance() {
        when(customers.findById(5L)).thenReturn(Optional.of(customer(5, "Borçlu", null, "0")));
        when(entries.balanceOf(5L)).thenReturn(new BigDecimal("10.00"));

        assertThatThrownBy(() -> service.delete(5L))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("code", "BALANCE_NOT_ZERO")
                .hasMessageContaining("10,00");
        verify(customers, never()).deleteById(anyLong());
        verify(entries, never()).deleteByCustomerId(anyLong());
    }

    @Test
    @DisplayName("[FR-08] bakiyesi sıfır müşteri önce hareketleri sonra kendisi silinir")
    void deletesSettledCustomer() {
        when(customers.findById(5L)).thenReturn(Optional.of(customer(5, "Kapalı Hesap", null, "0")));
        when(entries.balanceOf(5L)).thenReturn(new BigDecimal("0.00"));

        service.delete(5L);

        InOrder order = inOrder(entries, customers);
        order.verify(entries).deleteByCustomerId(5L);
        order.verify(customers).deleteById(5L);
    }

    @Test
    @DisplayName("[FR-13] müşteri kendi telefonunu koruyarak adını ve limitini değiştirebilir")
    void updatesCustomerKeepingOwnPhone() {
        // Hazırlık: telefon araması müşterinin kendisini bulur, bu bir çakışma sayılmamalı
        Customer current = customer(5, "Ayşe Yılmaz", "05321112233", "1000");
        when(customers.findById(5L)).thenReturn(Optional.of(current));
        when(customers.findByPhone("05321112233")).thenReturn(Optional.of(current));
        when(entries.balanceOf(5L)).thenReturn(new BigDecimal("250.00"));

        // Eylem
        CustomerAccount account = service.update(5L, "  Ayşe   Demir ", "0532 111 22 33", "", "1.500");

        // Doğrulama: veritabanına giden kayıt ve dönen hesap
        ArgumentCaptor<Customer> updated = ArgumentCaptor.forClass(Customer.class);
        verify(customers).update(updated.capture());
        assertThat(updated.getValue().id()).isEqualTo(5L);
        assertThat(updated.getValue().fullName()).isEqualTo("Ayşe Demir");
        assertThat(updated.getValue().phone()).isEqualTo("05321112233");
        assertThat(updated.getValue().creditLimit()).isEqualByComparingTo("1500");
        assertThat(updated.getValue().createdAt()).isEqualTo(current.createdAt());
        assertThat(account.balance()).isEqualByComparingTo("250");
    }

    @Test
    @DisplayName("[FR-13] başka müşterinin telefonu verilirse güncelleme reddedilir")
    void rejectsUpdateWithPhoneOfAnotherCustomer() {
        // Hazırlık: düzenlenen müşteri 5, istenen telefonun sahibi müşteri 3
        when(customers.findById(5L))
                .thenReturn(Optional.of(customer(5, "Ayşe Yılmaz", "05321112233", "1000")));
        when(customers.findByPhone("05442223344"))
                .thenReturn(Optional.of(customer(3, "Mehmet Öztürk", "05442223344", "0")));

        // Eylem ve doğrulama: numara boşluklu verilse de çakışma yakalanmalı
        assertThatThrownBy(() -> service.update(5L, "Ayşe Yılmaz", "0544 222 33 44", "", "1000"))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("code", "DUPLICATE_PHONE");

        // Hata vermek yetmez, kayıt da değişmemiş olmalı
        verify(customers, never()).update(any());
    }

    @Test
    @DisplayName("[FR-13] adı boş bırakılan müşteri güncellenmez")
    void rejectsUpdateWithBlankName() {
        when(customers.findById(5L))
                .thenReturn(Optional.of(customer(5, "Ayşe Yılmaz", "05321112233", "1000")));

        assertThatThrownBy(() -> service.update(5L, "   ", "05321112233", "", "1000"))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("field", "fullName");
        verify(customers, never()).update(any());
    }

    @Test
    @DisplayName("[FR-13] olmayan müşteri güncellenemez")
    void rejectsUpdateOfUnknownCustomer() {
        when(customers.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, "Ayşe Yılmaz", "05321112233", "", "1000"))
                .isInstanceOf(NotFoundException.class);
        verify(customers, never()).update(any());
    }

    @Test
    @DisplayName("[FR-13] limit mevcut borcun altına indirilebilir")
    void lowersLimitBelowCurrentDebt() {
        // Hazırlık: 250 TL borcu olan müşterinin limiti 1000 TL
        when(customers.findById(5L)).thenReturn(Optional.of(customer(5, "Ayşe Yılmaz", null, "1000")));
        when(entries.balanceOf(5L)).thenReturn(new BigDecimal("250.00"));

        // Eylem
        CustomerAccount account = service.update(5L, "Ayşe Yılmaz", "", "", "100");

        // Doğrulama: yeni limit kaydedilir, borç değişmez, kalan limit eksiye düşer
        ArgumentCaptor<Customer> updated = ArgumentCaptor.forClass(Customer.class);
        verify(customers).update(updated.capture());
        assertThat(updated.getValue().creditLimit()).isEqualByComparingTo("100");
        assertThat(account.balance()).isEqualByComparingTo("250");
        assertThat(account.getRemainingLimit()).isEqualByComparingTo("-150");
    }

    @Test
    @DisplayName("[FR-18] yeni müşterinin e-postası düzene sokularak kaydedilir")
    void registersNormalizedEmail() {
        when(customers.save(any())).thenAnswer(inv -> inv.<Customer>getArgument(0).withId(7));

        CustomerAccount account = service.register("Ayşe Yılmaz", "", " Ayse@Ornek.COM ", "");

        ArgumentCaptor<Customer> saved = ArgumentCaptor.forClass(Customer.class);
        verify(customers).save(saved.capture());
        assertThat(saved.getValue().email()).isEqualTo("ayse@ornek.com");
        assertThat(account.customer().email()).isEqualTo("ayse@ornek.com");
    }

    @Test
    @DisplayName("[FR-18] geçersiz e-postayla yeni müşteri kaydedilmez")
    void rejectsRegistrationWithInvalidEmail() {
        assertThatThrownBy(() -> service.register("Ayşe Yılmaz", "", "ayse@", ""))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("field", "email");
        verify(customers, never()).save(any());
    }

    @Test
    @DisplayName("[FR-18] mevcut müşterinin e-postası değiştirilebilir")
    void updatesEmail() {
        // Hazırlık: müşterinin kayıtlı bir adresi var
        when(customers.findById(5L)).thenReturn(Optional.of(customerWithEmail(5, "eski@ornek.com")));
        when(entries.balanceOf(5L)).thenReturn(new BigDecimal("0.00"));

        // Eylem
        CustomerAccount account = service.update(5L, "Ayşe Yılmaz", "", "yeni@ornek.com", "");

        // Doğrulama: veritabanına giden kayıt ve dönen hesap
        ArgumentCaptor<Customer> updated = ArgumentCaptor.forClass(Customer.class);
        verify(customers).update(updated.capture());
        assertThat(updated.getValue().id()).isEqualTo(5L);
        assertThat(updated.getValue().email()).isEqualTo("yeni@ornek.com");
        assertThat(account.customer().email()).isEqualTo("yeni@ornek.com");
    }

    @Test
    @DisplayName("[FR-18] düzenlemede geçersiz e-posta reddedilir, kayıt değişmez")
    void rejectsUpdateWithInvalidEmail() {
        when(customers.findById(5L)).thenReturn(Optional.of(customerWithEmail(5, "eski@ornek.com")));

        assertThatThrownBy(() -> service.update(5L, "Ayşe Yılmaz", "", "yeni@", ""))
                .isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("field", "email");
        verify(customers, never()).update(any());
    }

    @Test
    @DisplayName("[FR-08] olmayan müşteri için NotFoundException")
    void unknownCustomer() {
        when(customers.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getAccount(99L)).isInstanceOf(NotFoundException.class);
    }
}
