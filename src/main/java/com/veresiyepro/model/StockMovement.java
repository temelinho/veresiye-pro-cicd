package com.veresiyepro.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Ürünün stoğunu değiştiren tek bir hareket; stok bu hareketlerin toplamıdır.
 *
 * @param quantity stoğa etkisi: girişte artı, çıkışta eksi
 */
public record StockMovement(Long id, long productId, MovementType type, int quantity, LocalDateTime createdAt) {

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    // JSP (EL) erişimi için
    public String getCreatedAtText() { return createdAt.format(DISPLAY); }
    public MovementType getType() { return type; }
    public int getQuantity() { return quantity; }
}
