package com.veresiyepro.model;

import java.math.BigDecimal;

/**
 * Satıştaki bir ürün satırı.
 *
 * @param unitPrice satış anındaki fiyat; ürünün fiyatı sonradan değişse de aynı kalır
 */
public record SaleItem(long productId, String productName, int quantity, BigDecimal unitPrice) {

    public BigDecimal total() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    // JSP (EL) erişimi için
    public String getProductName() { return productName; }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getTotal() { return total(); }
}
