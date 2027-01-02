package com.veresiyepro.repository;

import com.veresiyepro.model.LedgerEntry;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface LedgerEntryRepository {

    LedgerEntry save(LedgerEntry entry);

    Optional<LedgerEntry> findById(long id);

    /**
     * Hareketi iptal edildi olarak işaretler; kayıt yoksa ya da zaten iptalse false döner.
     * Hareket bir satıştan geliyorsa ürünler aynı anda stoğa geri konur (FR-22).
     */
    boolean cancel(long id, LocalDateTime cancelledAt);

    /** Hareketler yeniden eskiye sıralı; iptal edilenler de dahildir. */
    List<LedgerEntry> findByCustomerId(long customerId);

    /** Toplam borç - toplam tahsilat; iptaller sayılmaz, hareket yoksa 0. */
    BigDecimal balanceOf(long customerId);

    /** Hareketi olan tüm müşterilerin bakiyeleri (customerId -> bakiye). */
    Map<Long, BigDecimal> allBalances();

    int deleteByCustomerId(long customerId);
}
