package com.veresiyepro.service;

import com.veresiyepro.model.Category;
import com.veresiyepro.model.Customer;
import com.veresiyepro.model.EntryType;
import com.veresiyepro.model.LedgerEntry;
import com.veresiyepro.model.MovementType;
import com.veresiyepro.model.Product;
import com.veresiyepro.model.Role;
import com.veresiyepro.model.Sale;
import com.veresiyepro.model.StockMovement;
import com.veresiyepro.model.User;
import com.veresiyepro.repository.CustomerRepository;
import com.veresiyepro.repository.LedgerEntryRepository;
import com.veresiyepro.repository.ProductRepository;
import com.veresiyepro.repository.SaleRepository;
import com.veresiyepro.repository.StockRepository;
import com.veresiyepro.service.SaleService.Line;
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
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("SaleService - satış ve stok kuralları (mock repository)")
class SaleServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2027-01-02T09:30:00Z"), ZoneId.of("Europe/Istanbul"));
    private static final LocalDateTime NOW = LocalDateTime.now(CLOCK);
    private static final Category FOOD = new Category(1L, "Gıda");
    private static final User SELLER =
            new User(1L, "kasa1", "özet", "Kasa", new Role("CASHIER", "Kasiyer", Set.of()), true, NOW);

    @Mock
    CustomerRepository customers;
    @Mock
    LedgerEntryRepository entries;
    @Mock
    ProductRepository products;
    @Mock
    SaleRepository sales;
    @Mock
    StockRepository stock;

    SaleService service;

    @BeforeEach
    void setUp() {
        service = new SaleService(customers, entries, products, sales, stock, CLOCK);
        givenCustomer("0", "0.00");
        givenProduct(1, "Ekmek", "15.00", 10, true);
        givenProduct(2, "Süt", "42.50", 3, true);
        lenient().when(sales.save(any(), any())).thenAnswer(inv -> inv.<Sale>getArgument(0).withIds(7, 70));
    }

    private void givenCustomer(String limit, String balance) {
        lenient().when(customers.findById(1)).thenReturn(Optional.of(
                new Customer(1L, "Müşteri", null, null, new BigDecimal(limit), NOW)));
        lenient().when(entries.balanceOf(1)).thenReturn(new BigDecimal(balance));
    }

    private void givenProduct(long id, String name, String price, long stock, boolean active) {
        lenient().when(products.findById(id)).thenReturn(Optional.of(
                new Product(id, name, FOOD, new BigDecimal(price), stock, active)));
    }

    private void assertRefused(String code, Line... lines) {
        assertThatThrownBy(() -> service.sell(SELLER, 1, List.of(lines)))
                .isInstanceOf(BusinessRuleException.class).hasFieldOrPropertyWithValue("code", code);
        verifyNoInteractions(sales);
    }

    private void assertInvalid(String field, Line... lines) {
        assertThatThrownBy(() -> service.sell(SELLER, 1, List.of(lines)))
                .isInstanceOf(ValidationException.class).hasFieldOrPropertyWithValue("field", field);
        verifyNoInteractions(sales);
    }

    @Test
    @DisplayName("[FR-22] satışın toplamı, açıklaması ve satanı borç hareketiyle birlikte kaydedilir")
    void sellsProducts() {
        Sale sale = service.sell(SELLER, 1, List.of(new Line("1", "2"), new Line(" 2 ", " 1 ")));

        ArgumentCaptor<LedgerEntry> debt = ArgumentCaptor.forClass(LedgerEntry.class);
        verify(sales).save(any(), debt.capture());
        assertThat(debt.getValue().type()).isEqualTo(EntryType.DEBT);
        assertThat(debt.getValue().customerId()).isEqualTo(1);
        assertThat(debt.getValue().amount()).isEqualTo(new BigDecimal("72.50"));
        assertThat(debt.getValue().description()).isEqualTo("Satış: 2 Ekmek, 1 Süt");
        assertThat(sale.id()).isEqualTo(7L);
        assertThat(sale.entryId()).isEqualTo(70L);
        assertThat(sale.soldBy()).isEqualTo("kasa1");
        assertThat(sale.createdAt()).isEqualTo(NOW);
        assertThat(sale.total()).isEqualTo(new BigDecimal("72.50"));
    }

    @Test
    @DisplayName("[FR-22] uzun açıklama 200 karaktere kısaltılır")
    void shortensDescription() {
        givenProduct(3, "x".repeat(100), "1.00", 10, true);
        givenProduct(4, "y".repeat(100), "1.00", 10, true);

        service.sell(SELLER, 1, List.of(new Line("3", "1"), new Line("4", "1")));

        ArgumentCaptor<LedgerEntry> debt = ArgumentCaptor.forClass(LedgerEntry.class);
        verify(sales).save(any(), debt.capture());
        assertThat(debt.getValue().description()).hasSize(200).startsWith("Satış: 1 xxx").endsWith("…");
    }

    @Test
    @DisplayName("[FR-22] stoğun tamamı satılabilir, bir fazlası satılamaz")
    void stockLimit() {
        assertRefused("INSUFFICIENT_STOCK", new Line("2", "4"));
        assertThat(service.sell(SELLER, 1, List.of(new Line("2", "3")))).isNotNull();
    }

    @Test
    @DisplayName("[FR-22] satışa kapalı ürün satılamaz")
    void inactiveProduct() {
        givenProduct(1, "Ekmek", "15.00", 10, false);

        assertRefused("PRODUCT_INACTIVE", new Line("1", "1"));
    }

    @Test
    @DisplayName("[FR-07][FR-22] satış veresiye limitine kadar yapılır, limiti aşamaz")
    void creditLimit() {
        givenCustomer("100", "55.01");
        assertRefused("CREDIT_LIMIT_EXCEEDED", new Line("1", "3"));

        givenCustomer("100", "55.00");
        assertThat(service.sell(SELLER, 1, List.of(new Line("1", "3")))).isNotNull();
    }

    @Test
    @DisplayName("[FR-22] satış tutarı 1.000.000 ₺ olabilir, fazlası olamaz")
    void maximumTotal() {
        givenProduct(3, "Buzdolabı", "500000.00", 10, true);
        givenProduct(4, "Sakız", "0.01", 10, true);

        assertInvalid("items", new Line("3", "2"), new Line("4", "1"));
        assertThat(service.sell(SELLER, 1, List.of(new Line("3", "2"))).total()).isEqualByComparingTo("1000000");
    }

    @ParameterizedTest(name = "[FR-22] geçersiz adet: \"{0}\"")
    @NullSource
    @ValueSource(strings = {"", "0", "-1", "1,5", "abc", "10001", "99999999999"})
    void invalidQuantity(String quantity) {
        assertInvalid("quantity", new Line("1", quantity));
    }

    @Test
    @DisplayName("[FR-22] boş satış, yinelenen ürün ve olmayan ürün reddedilir")
    void invalidItems() {
        assertInvalid("items");
        assertInvalid("items", new Line("1", "1"), new Line("1", "2"));
        assertInvalid("items", new Line("99", "1"));
        assertInvalid("items", new Line(null, "1"));
        assertInvalid("items", new Line("x", "1"));
    }

    @Test
    @DisplayName("[FR-22] olmayan müşteriye satış yapılamaz, olmayan satış okunamaz")
    void notFound() {
        assertThatThrownBy(() -> service.sell(SELLER, 9, List.of(new Line("1", "1"))))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.history(9)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.get(9)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.movements(9)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("[FR-22] elle stok girişi artı, çıkışı eksi hareket yazar")
    void movesStock() {
        service.moveStock(1, "IN", "5");
        service.moveStock(1, "OUT", "10");

        ArgumentCaptor<StockMovement> saved = ArgumentCaptor.forClass(StockMovement.class);
        verify(stock, times(2)).save(saved.capture());
        assertThat(saved.getAllValues()).containsExactly(
                new StockMovement(null, 1, MovementType.IN, 5, NOW),
                new StockMovement(null, 1, MovementType.OUT, -10, NOW));
    }

    @Test
    @DisplayName("[FR-22] stoktan fazla çıkış ve elle satış hareketi yapılamaz")
    void stockRefusals() {
        assertThatThrownBy(() -> service.moveStock(1, "OUT", "11"))
                .hasFieldOrPropertyWithValue("code", "INSUFFICIENT_STOCK");
        assertThatThrownBy(() -> service.moveStock(1, "SALE", "1")).hasFieldOrPropertyWithValue("field", "type");
        assertThatThrownBy(() -> service.moveStock(1, null, "1")).hasFieldOrPropertyWithValue("field", "type");
        assertThatThrownBy(() -> service.moveStock(9, "IN", "1")).isInstanceOf(NotFoundException.class);
        verifyNoInteractions(stock);
    }
}
