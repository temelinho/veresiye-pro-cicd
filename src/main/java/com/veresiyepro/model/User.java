package com.veresiyepro.model;

import java.time.LocalDateTime;

/**
 * Uygulamaya giriş yapabilen kişi (FR-20).
 *
 * @param passwordHash parolanın tuzlu özeti; ekrana, loga veya API yanıtına yazılmaz
 * @param active       false ise giriş yapamaz
 */
public record User(Long id, String username, String passwordHash, String fullName, Role role, boolean active,
                   LocalDateTime createdAt) {

    public boolean can(Permission permission) {
        return role.permissions().contains(permission);
    }

    /** JSP'de {@code currentUser.can('SHOP_EDIT')} biçiminde kullanılır. */
    public boolean can(String permission) {
        return can(Permission.valueOf(permission));
    }

    public User withId(long newId) {
        return new User(newId, username, passwordHash, fullName, role, active, createdAt);
    }

    /** Kayıt metne çevrilirse parola özeti görünmesin. */
    @Override
    public String toString() {
        return "User[id=" + id + ", username=" + username + ", role=" + role.code() + ", active=" + active + "]";
    }

    // JSP (EL) erişimi için
    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public Role getRole() { return role; }
    public boolean isActive() { return active; }
}
