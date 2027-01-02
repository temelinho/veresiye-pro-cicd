package com.veresiyepro.model;

import java.math.BigDecimal;

/**
 * Dükkânda satılan ürün (FR-21).
 *
 * @param price  satış fiyatı
 * @param active false ise satışa kapalıdır; kayıt silinmez
 */
public record Product(Long id, String name, Category category, BigDecimal price, boolean active) {

    public Product withId(long newId) {
        return new Product(newId, name, category, price, active);
    }

    // JSP (EL) erişimi için
    public Long getId() { return id; }
    public String getName() { return name; }
    public Category getCategory() { return category; }
    public BigDecimal getPrice() { return price; }
    public boolean isActive() { return active; }
}
