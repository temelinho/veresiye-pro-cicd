package com.veresiyepro.model;

import java.math.BigDecimal;

/** Müşteri + güncel bakiyesi (bakiye = toplam borç - toplam tahsilat). */
public record CustomerAccount(Customer customer, BigDecimal balance) {

    public boolean isDebtor() {
        return balance.signum() > 0;
    }

    /** Limit tanımlıysa kalan veresiye hakkı, değilse null. */
    public BigDecimal getRemainingLimit() {
        return customer.hasCreditLimit() ? customer.creditLimit().subtract(balance) : null;
    }

    public Customer getCustomer() { return customer; }
    public BigDecimal getBalance() { return balance; }
    public boolean getDebtor() { return isDebtor(); }
}
