package com.veresiyepro.model;

/** Stok hareketinin nedeni (FR-22). */
public enum MovementType {
    IN("Stok girişi"),
    OUT("Fire / düzeltme"),
    SALE("Satış"),
    SALE_CANCEL("Satış iptali");

    private final String label;

    MovementType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
