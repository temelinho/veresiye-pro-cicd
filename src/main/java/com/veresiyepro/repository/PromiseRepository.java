package com.veresiyepro.repository;

import com.veresiyepro.model.PaymentPromise;
import com.veresiyepro.model.PromiseStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** {@code today}, sözün gününün geçip geçmediğini belirlemek için verilir. */
public interface PromiseRepository {

    long save(PaymentPromise promise);

    /** Yalnızca açık sözün durumunu değiştirir; söz açık değilse false döner. */
    boolean close(long id, PromiseStatus status);

    Optional<PaymentPromise> findById(long id, LocalDate today);

    /** Açık sözler, günü en yakın olan önce. */
    List<PaymentPromise> findOpen(LocalDate today);

    /** Müşterinin bütün sözleri, yeniden eskiye. */
    List<PaymentPromise> findByCustomerId(long customerId, LocalDate today);
}
