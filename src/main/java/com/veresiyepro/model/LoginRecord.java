package com.veresiyepro.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Giriş denemesi (FR-24).
 *
 * @param username kayıtlı bir kullanıcı adı değilse null; kullanıcı adı yerine yanlışlıkla yazılan parola saklanmasın
 * @param api      true ise API'den, false ise giriş sayfasından
 */
public record LoginRecord(Long id, String username, boolean api, boolean success, LocalDateTime createdAt) {

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    // JSP (EL) erişimi için
    public String getUsername() { return username; }
    public boolean isApi() { return api; }
    public boolean isSuccess() { return success; }
    public String getCreatedAtText() { return createdAt.format(DISPLAY); }
}
