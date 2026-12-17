package com.veresiyepro.model;

import java.math.BigDecimal;

/** Esnafın genel durumu: toplam alacak ve borçlu müşteri sayısı. */
public record LedgerSummary(BigDecimal totalReceivable, int debtorCount, int customerCount) {

    public BigDecimal getTotalReceivable() { return totalReceivable; }
    public int getDebtorCount() { return debtorCount; }
    public int getCustomerCount() { return customerCount; }
}
