package com.veresiyepro.model;

/** Cari hareket türü: veresiye (borç) veya tahsilat (ödeme). */
public enum EntryType {
    DEBT("Veresiye"),
    PAYMENT("Tahsilat");

    private final String label;

    EntryType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
