package com.veresiyepro.model;

import java.util.Set;

/** Kullanıcı rolü (FR-20). */
public record Role(String code, String name, Set<Permission> permissions) {

    /** Uygulama açılırken ortam değişkenindeki hesaba verilen rol. */
    public static final String ADMIN = "ADMIN";

    // JSP (EL) erişimi için
    public String getCode() { return code; }
    public String getName() { return name; }
}
