package com.veresiyepro.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Müşterinin cari hesabındaki tek bir hareket (borç ya da tahsilat). */
public record LedgerEntry(Long id, long customerId, EntryType type, BigDecimal amount,
                          String description, LocalDateTime createdAt) {

    public LedgerEntry withId(long newId) {
        return new LedgerEntry(newId, customerId, type, amount, description, createdAt);
    }

    /** Bakiyeye etkisi: borç artırır, tahsilat azaltır. */
    public BigDecimal signedAmount() {
        return type == EntryType.DEBT ? amount : amount.negate();
    }

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    /** Ekranda gösterim için: 17.12.2026 14:05 */
    public String getCreatedAtText() {
        return createdAt == null ? "" : createdAt.format(DISPLAY);
    }

    public Long getId() { return id; }
    public long getCustomerId() { return customerId; }
    public EntryType getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public String getDescription() { return description; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
