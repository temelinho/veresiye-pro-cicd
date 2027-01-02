package com.veresiyepro.service;

import com.veresiyepro.model.Category;
import com.veresiyepro.model.Product;
import com.veresiyepro.repository.CategoryRepository;
import com.veresiyepro.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService - ürün ve kategori kuralları (mock repository)")
class ProductServiceTest {

    private static final Category FOOD = new Category(1L, "Gıda");
    private static final Category CLEANING = new Category(2L, "Temizlik");
    private static final Product MILK = new Product(10L, "Süt", FOOD, new BigDecimal("42.50"), 24, true);

    @Mock
    CategoryRepository categories;
    @Mock
    ProductRepository products;

    ProductService service;

    @BeforeEach
    void setUp() {
        service = new ProductService(categories, products);
        lenient().when(categories.findById(1)).thenReturn(Optional.of(FOOD));
    }

    private static void assertCode(Runnable work, String code) {
        assertThatThrownBy(work::run).isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("code", code);
    }

    private static void assertInvalid(Runnable work, String field) {
        assertThatThrownBy(work::run).isInstanceOf(ValidationException.class)
                .hasFieldOrPropertyWithValue("field", field);
    }

    @Test
    @DisplayName("[FR-21] ürün temizlenmiş adı, kategorisi ve fiyatıyla satışa açık eklenir")
    void createsProduct() {
        when(products.save(any())).thenAnswer(inv -> inv.<Product>getArgument(0).withId(5));

        Product created = service.create("  Tam   Buğday Ekmeği ", "1", "1.250,50");

        assertThat(created.id()).isEqualTo(5L);
        assertThat(created.name()).isEqualTo("Tam Buğday Ekmeği");
        assertThat(created.category()).isEqualTo(FOOD);
        assertThat(created.price()).isEqualByComparingTo("1250.50");
        assertThat(created.stock()).isZero();
        assertThat(created.active()).isTrue();
    }

    @Test
    @DisplayName("[FR-21] aynı adlı ürün, Türkçe harf büyüklüğü farklı olsa da eklenemez")
    void duplicateProduct() {
        when(products.findAll()).thenReturn(List.of(new Product(1L, "ILIK SÜT", FOOD, BigDecimal.TEN, 0, true)));

        assertCode(() -> service.create("ılık süt", "1", "10"), "DUPLICATE_PRODUCT");
        verify(products, never()).save(any());
    }

    @ParameterizedTest(name = "[FR-21] geçersiz fiyat: \"{0}\"")
    @NullSource
    @ValueSource(strings = {"", "0", "-5", "abc", "1,255", "1000000,01"})
    void invalidPrice(String price) {
        assertInvalid(() -> service.create("Ekmek", "1", price), "price");
    }

    @ParameterizedTest(name = "[FR-21] geçersiz kategori: \"{0}\"")
    @NullSource
    @ValueSource(strings = {"", "abc", "99"})
    void invalidCategory(String categoryId) {
        assertInvalid(() -> service.create("Ekmek", categoryId, "10"), "categoryId");
    }

    @Test
    @DisplayName("[FR-21] boş, 101 karakterlik veya denetim karakterli ürün adı reddedilir")
    void invalidName() {
        assertInvalid(() -> service.create(" ", "1", "10"), "name");
        assertInvalid(() -> service.create("x".repeat(101), "1", "10"), "name");
        assertInvalid(() -> service.create("Ek\u0007mek", "1", "10"), "name");
    }

    @Test
    @DisplayName("[FR-21] ürün kendi adıyla kaydedilebilir, satışa kapatılır ve stoğu korunur")
    void updatesProduct() {
        when(products.findById(10)).thenReturn(Optional.of(MILK));
        when(products.findAll()).thenReturn(List.of(MILK));

        Product updated = service.update(10, "SÜT", "1", "45", false);

        assertThat(updated.price()).isEqualByComparingTo("45");
        assertThat(updated.active()).isFalse();
        assertThat(updated.stock()).isEqualTo(24);
        verify(products).update(updated);
    }

    @Test
    @DisplayName("[FR-21] ürüne başka ürünün adı verilemez, olmayan ürün değiştirilemez")
    void updateRefusals() {
        when(products.findById(anyLong())).thenReturn(Optional.empty());
        when(products.findById(10)).thenReturn(Optional.of(MILK));
        when(products.findAll()).thenReturn(List.of(MILK, new Product(11L, "Ayran", FOOD, BigDecimal.TEN, 0, true)));

        assertCode(() -> service.update(10, "ayran", "1", "45", true), "DUPLICATE_PRODUCT");
        assertThatThrownBy(() -> service.update(99, "Kola", "1", "45", true)).isInstanceOf(NotFoundException.class);
        verify(products, never()).update(any());
    }

    @ParameterizedTest(name = "[FR-21] \"{0}\" araması -> {1}")
    @CsvSource(nullValues = "-", value = {
            "-,       'Çay, Deterjan, Süt'",
            "ÇAY,     Çay",
            "temizl,  Deterjan",
            "GIDA,    'Çay, Süt'",
            "yok,     ''"
    })
    void search(String query, String expected) {
        when(products.findAll()).thenReturn(List.of(MILK,
                new Product(11L, "Deterjan", CLEANING, BigDecimal.TEN, 0, true),
                new Product(12L, "Çay", FOOD, BigDecimal.TEN, 0, true)));

        assertThat(String.join(", ", service.list(query).stream().map(Product::name).toList())).isEqualTo(expected);
    }

    @Test
    @DisplayName("[FR-21] kategori eklenir; aynı ad, boş ad ve 51 karakter reddedilir")
    void addsCategory() {
        when(categories.findAll()).thenReturn(List.of(FOOD));
        when(categories.save(anyString())).thenAnswer(inv -> new Category(3L, inv.getArgument(0)));

        assertThat(service.addCategory("  İçecek ").name()).isEqualTo("İçecek");
        assertCode(() -> service.addCategory("GIDA"), "DUPLICATE_CATEGORY");
        assertInvalid(() -> service.addCategory(" "), "name");
        assertInvalid(() -> service.addCategory("x".repeat(51)), "name");
    }

    @Test
    @DisplayName("[FR-21] içinde ürün olan kategori silinemez, boş kategori silinir")
    void deletesOnlyEmptyCategory() {
        when(categories.findById(2)).thenReturn(Optional.of(CLEANING));
        when(products.findAll()).thenReturn(List.of(MILK));

        assertCode(() -> service.deleteCategory(1), "CATEGORY_NOT_EMPTY");
        service.deleteCategory(2);

        verify(categories, never()).deleteById(1);
        verify(categories).deleteById(2);
        assertThatThrownBy(() -> service.deleteCategory(9)).isInstanceOf(NotFoundException.class);
    }
}
