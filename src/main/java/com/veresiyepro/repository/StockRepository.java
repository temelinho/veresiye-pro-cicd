package com.veresiyepro.repository;

import com.veresiyepro.model.StockMovement;

import java.util.List;

public interface StockRepository {

    void save(StockMovement movement);

    /** Yeniden eskiye sıralı. */
    List<StockMovement> findByProductId(long productId);
}
