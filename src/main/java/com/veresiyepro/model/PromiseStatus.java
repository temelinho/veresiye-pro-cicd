package com.veresiyepro.model;

/** Ödeme sözünün durumu (FR-23). */
public enum PromiseStatus {
    OPEN,
    /** Müşteri sözünü tuttu. */
    KEPT,
    CANCELLED
}
