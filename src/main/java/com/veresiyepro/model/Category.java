package com.veresiyepro.model;

/** Ürün kategorisi (FR-21). */
public record Category(Long id, String name) {

    // JSP (EL) erişimi için
    public Long getId() { return id; }
    public String getName() { return name; }
}
