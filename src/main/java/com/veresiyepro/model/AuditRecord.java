package com.veresiyepro.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Başarıyla yapılmış bir değişikliğin kaydı (FR-24).
 *
 * @param action  işlem için gereken yetki, işlemin türünü gösterir
 * @param request istek ve ilgili kayıt numaraları, ör. "POST /customers/entries customerId=3"
 * @param detail  kullanıcıya gösterilen sonuç mesajı; API isteklerinde null
 */
public record AuditRecord(Long id, String username, Permission action, String request, String detail,
                          LocalDateTime createdAt) {

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    // JSP (EL) erişimi için
    public String getUsername() { return username; }
    public Permission getAction() { return action; }
    public String getRequest() { return request; }
    public String getDetail() { return detail; }
    public String getCreatedAtText() { return createdAt.format(DISPLAY); }
}
