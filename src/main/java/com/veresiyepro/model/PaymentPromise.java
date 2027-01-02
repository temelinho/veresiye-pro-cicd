package com.veresiyepro.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Müşterinin "şu gün şu kadar öderim" sözü (FR-23). Borcu değiştirmez; ödeme ayrıca tahsilat olarak girilir.
 *
 * @param overdue söz açık ve günü geçmişse true
 */
public record PaymentPromise(Long id, long customerId, String customerName, LocalDate dueDate, BigDecimal amount,
                             PromiseStatus status, LocalDateTime createdAt, boolean overdue) {

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    public PaymentPromise withStatus(PromiseStatus newStatus) {
        return new PaymentPromise(id, customerId, customerName, dueDate, amount, newStatus, createdAt,
                newStatus == PromiseStatus.OPEN && overdue);
    }

    // JSP (EL) erişimi için
    public Long getId() { return id; }
    public long getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public String getDueDateText() { return dueDate.format(DISPLAY); }
    public BigDecimal getAmount() { return amount; }
    public boolean isOverdue() { return overdue; }
}
