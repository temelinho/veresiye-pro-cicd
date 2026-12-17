package com.veresiyepro.repository;

import com.veresiyepro.model.LedgerEntry;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface LedgerEntryRepository {

    LedgerEntry save(LedgerEntry entry);

    /** Hareketler yeniden eskiye sıralı. */
    List<LedgerEntry> findByCustomerId(long customerId);

    /** Toplam borç - toplam tahsilat; hareket yoksa 0. */
    BigDecimal balanceOf(long customerId);

    /** Hareketi olan tüm müşterilerin bakiyeleri (customerId -> bakiye). */
    Map<Long, BigDecimal> allBalances();

    int deleteByCustomerId(long customerId);
}
