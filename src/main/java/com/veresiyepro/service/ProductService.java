package com.veresiyepro.service;

import com.veresiyepro.model.Category;
import com.veresiyepro.model.Product;
import com.veresiyepro.repository.CategoryRepository;
import com.veresiyepro.repository.ProductRepository;
import com.veresiyepro.util.Money;
import com.veresiyepro.util.Names;

import java.math.BigDecimal;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;

/** Ürün ve kategori kuralları (FR-21). */
public class ProductService {

    static final int MAX_PRODUCT_NAME = 100;
    static final int MAX_CATEGORY_NAME = 50;

    private final CategoryRepository categories;
    private final ProductRepository products;

    public ProductService(CategoryRepository categories, ProductRepository products) {
        this.categories = categories;
        this.products = products;
    }

    /** Ada göre sıralı. */
    public List<Category> categories() {
        Collator collator = Collator.getInstance(Names.TR);
        return categories.findAll().stream().sorted(Comparator.comparing(Category::name, collator)).toList();
    }

    public synchronized Category addCategory(String rawName) {
        String name = normalizeName(rawName, "name", "Kategori adı", MAX_CATEGORY_NAME);
        if (categories.findAll().stream().anyMatch(c -> sameName(c.name(), name))) {
            throw new BusinessRuleException("DUPLICATE_CATEGORY", "Bu kategori zaten var: " + name);
        }
        return categories.save(name);
    }

    /** Ürünü olan kategori silinemez. */
    public synchronized Category deleteCategory(long id) {
        Category category = categories.findById(id)
                .orElseThrow(() -> new NotFoundException("Kategori bulunamadı: " + id));
        if (products.findAll().stream().anyMatch(p -> p.category().id().equals(id))) {
            throw new BusinessRuleException("CATEGORY_NOT_EMPTY",
                    "İçinde ürün olan kategori silinemez: " + category.name());
        }
        categories.deleteById(id);
        return category;
    }

    /**
     * Ürünleri ada göre sıralı listeler.
     *
     * @param query ürün veya kategori adında aranacak metin (Türkçe harf duyarsız); boşsa hepsi
     */
    public List<Product> list(String query) {
        Collator collator = Collator.getInstance(Names.TR);
        return products.findAll().stream()
                .filter(p -> Names.containsIgnoreCase(p.name(), query)
                        || Names.containsIgnoreCase(p.category().name(), query))
                .sorted(Comparator.comparing(Product::name, collator))
                .toList();
    }

    public Product get(long id) {
        return products.findById(id).orElseThrow(() -> new NotFoundException("Ürün bulunamadı: " + id));
    }

    public synchronized Product create(String rawName, String categoryId, String rawPrice) {
        String name = normalizeName(rawName, "name", "Ürün adı", MAX_PRODUCT_NAME);
        Category category = requireCategory(categoryId);
        BigDecimal price = Money.parseAmount(rawPrice, "price");
        requireNameAvailable(name, null);
        return products.save(new Product(null, name, category, price, 0, true));
    }

    /** Ürün silinmez; satılmayacaksa {@code active} false yapılır. */
    public synchronized Product update(long id, String rawName, String categoryId, String rawPrice, boolean active) {
        Product current = get(id);
        String name = normalizeName(rawName, "name", "Ürün adı", MAX_PRODUCT_NAME);
        Category category = requireCategory(categoryId);
        BigDecimal price = Money.parseAmount(rawPrice, "price");
        requireNameAvailable(name, id);
        Product updated = new Product(id, name, category, price, current.stock(), active);
        products.update(updated);
        return updated;
    }

    private void requireNameAvailable(String name, Long ownId) {
        if (products.findAll().stream().anyMatch(p -> !p.id().equals(ownId) && sameName(p.name(), name))) {
            throw new BusinessRuleException("DUPLICATE_PRODUCT", "Bu ürün zaten var: " + name);
        }
    }

    private Category requireCategory(String rawId) {
        try {
            return categories.findById(Long.parseLong(rawId == null ? "" : rawId.trim())).orElseThrow(
                    () -> new ValidationException("categoryId", "Geçerli bir kategori seçin"));
        } catch (NumberFormatException e) {
            throw new ValidationException("categoryId", "Geçerli bir kategori seçin");
        }
    }

    private static boolean sameName(String a, String b) {
        return a.toLowerCase(Names.TR).equals(b.toLowerCase(Names.TR));
    }

    private static String normalizeName(String raw, String field, String label, int maxLength) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException(field, label + " boş olamaz");
        }
        String name = raw.trim().replaceAll("\\s+", " ");
        if (name.length() > maxLength) {
            throw new ValidationException(field, label + " en fazla " + maxLength + " karakter olabilir");
        }
        if (name.codePoints().anyMatch(Character::isISOControl)) {
            throw new ValidationException(field, label + " geçersiz karakter içeriyor");
        }
        return name;
    }
}
