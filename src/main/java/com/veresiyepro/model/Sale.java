package com.veresiyepro.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Müşteriye ürün seçilerek yapılan veresiye satış (FR-22).
 *
 * @param entryId   satışın müşteri hesabına yazdığı borç hareketi
 * @param soldBy    satışı yapan kullanıcı adı
 * @param cancelled borç hareketi iptal edildiyse true
 */
public record Sale(Long id, long customerId, Long entryId, String soldBy, LocalDateTime createdAt, boolean cancelled,
                   List<SaleItem> items) {

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    public BigDecimal total() {
        return items.stream().map(SaleItem::total).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }

    public Sale withIds(long newId, long newEntryId) {
        return new Sale(newId, customerId, newEntryId, soldBy, createdAt, cancelled, items);
    }

    // JSP (EL) erişimi için
    public Long getId() { return id; }
    public long getCustomerId() { return customerId; }
    public String getSoldBy() { return soldBy; }
    public String getCreatedAtText() { return createdAt.format(DISPLAY); }
    public boolean isCancelled() { return cancelled; }
    public List<SaleItem> getItems() { return items; }
    public BigDecimal getTotal() { return total(); }
}
