package com.veresiyepro.repository;

import com.veresiyepro.model.LedgerEntry;
import com.veresiyepro.model.Sale;

import java.util.List;
import java.util.Optional;

public interface SaleRepository {

    /** Borç hareketini, satışı, satırlarını ve stok düşüşünü birlikte kaydeder; biri olmazsa hiçbiri olmaz. */
    Sale save(Sale sale, LedgerEntry debt);

    Optional<Sale> findById(long id);

    /** Yeniden eskiye sıralı. */
    List<Sale> findByCustomerId(long customerId);
}
