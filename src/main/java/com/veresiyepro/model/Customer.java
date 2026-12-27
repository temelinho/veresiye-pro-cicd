package com.veresiyepro.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Esnafın cari hesabı olan müşteri.
 *
 * @param email       borç hatırlatmasının gideceği adres; girilmemişse null
 * @param creditLimit veresiye limiti; 0 ise limitsiz
 */
public record Customer(Long id, String fullName, String phone, String email, BigDecimal creditLimit,
                       LocalDateTime createdAt) {

    public Customer withId(long newId) {
        return new Customer(newId, fullName, phone, email, creditLimit, createdAt);
    }

    public boolean hasCreditLimit() {
        return creditLimit != null && creditLimit.signum() > 0;
    }

    // JSP (EL) erişimi için JavaBean tarzı getter'lar
    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public BigDecimal getCreditLimit() { return creditLimit; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
