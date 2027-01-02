package com.veresiyepro.service;

import com.veresiyepro.model.Role;
import com.veresiyepro.model.User;
import com.veresiyepro.repository.UserRepository;
import com.veresiyepro.util.Passwords;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** Kullanıcı ve rol kuralları (FR-20). */
public class UserService {

    public static final int MIN_PASSWORD = 8;
    public static final int MAX_PASSWORD = 100;
    static final int MAX_NAME_LENGTH = 100;

    private static final Pattern USERNAME = Pattern.compile("[a-z0-9][a-z0-9._-]{2,49}");
    /** Olmayan kullanıcıda da özet hesaplanır; yanıt süresinden kullanıcının varlığı anlaşılmasın. */
    private static final String UNKNOWN_USER_HASH = Passwords.hash("olmayan kullanıcı");

    private final UserRepository users;
    private final Clock clock;

    public UserService(UserRepository users, Clock clock) {
        this.users = users;
        this.clock = clock;
    }

    /** Parola yanlışsa veya hesap kapalıysa boş döner. */
    public Optional<User> authenticate(String username, String password) {
        if (username == null || password == null) {
            return Optional.empty();
        }
        Optional<User> user = users.findByUsername(username);
        boolean passwordOk = Passwords.matches(password, user.map(User::passwordHash).orElse(UNKNOWN_USER_HASH));
        return user.filter(u -> passwordOk && u.active());
    }

    /** Oturumdaki kullanıcının güncel hali; hesap kapatıldıysa boş döner. */
    public Optional<User> findActive(String username) {
        return users.findByUsername(username).filter(User::active);
    }

    public List<User> list() {
        return users.findAll();
    }

    public List<Role> roles() {
        return users.findRoles();
    }

    public User get(long id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("Kullanıcı bulunamadı: " + id));
    }

    public synchronized User create(String username, String fullName, String password, String roleCode) {
        String login = normalizeUsername(username);
        String name = normalizeName(fullName);
        requirePassword(password);
        Role role = requireRole(roleCode);
        if (users.findByUsername(login).isPresent()) {
            throw new BusinessRuleException("DUPLICATE_USERNAME", "Bu kullanıcı adı zaten kullanılıyor: " + login);
        }
        return users.save(new User(null, login, Passwords.hash(password), name, role, true, LocalDateTime.now(clock)));
    }

    /**
     * Kullanıcının adını, rolünü ve etkinliğini değiştirir.
     *
     * @param actor    değişikliği yapan kullanıcı; kendi rolünü değiştiremez ve kendi hesabını kapatamaz,
     *                 böylece sistem yöneticisiz kalmaz
     * @param password yeni parola; boşsa eski parola kalır
     */
    public synchronized User update(User actor, long id, String fullName, String roleCode, boolean active,
                                    String password) {
        User current = get(id);
        String name = normalizeName(fullName);
        Role role = requireRole(roleCode);
        boolean changePassword = password != null && !password.isEmpty();
        if (changePassword) {
            requirePassword(password);
        }
        if (actor.id().equals(current.id()) && (!active || !role.code().equals(current.role().code()))) {
            throw new BusinessRuleException("OWN_ACCOUNT",
                    "Kendi rolünüzü değiştiremez ve kendi hesabınızı kapatamazsınız");
        }
        User updated = new User(current.id(), current.username(),
                changePassword ? Passwords.hash(password) : current.passwordHash(), name, role, active,
                current.createdAt());
        users.update(updated);
        return updated;
    }

    /** Ayarlardaki hesabı her açılışta etkin yönetici yapar; böylece yönetici parolası unutulsa da girilebilir. */
    public synchronized void ensureAdmin(String username, String password) {
        Role admin = requireRole(Role.ADMIN);
        Optional<User> existing = users.findByUsername(username);
        if (existing.isEmpty()) {
            users.save(new User(null, username, Passwords.hash(password), "Yönetici", admin, true,
                    LocalDateTime.now(clock)));
            return;
        }
        User user = existing.get();
        String hash = Passwords.matches(password, user.passwordHash())
                ? user.passwordHash() : Passwords.hash(password);
        users.update(new User(user.id(), username, hash, user.fullName(), admin, true, user.createdAt()));
    }

    private Role requireRole(String code) {
        return users.findRoles().stream().filter(r -> r.code().equals(code)).findFirst()
                .orElseThrow(() -> new ValidationException("role", "Geçerli bir rol seçin"));
    }

    private static String normalizeUsername(String raw) {
        String username = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        if (!USERNAME.matcher(username).matches()) {
            throw new ValidationException("username", "Kullanıcı adı 3-50 karakter olmalı; yalnızca a-z, 0-9, "
                    + "nokta, tire ve alt çizgi kullanılabilir");
        }
        return username;
    }

    private static String normalizeName(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("fullName", "Ad soyad boş olamaz");
        }
        String name = raw.trim().replaceAll("\\s+", " ");
        if (name.length() > MAX_NAME_LENGTH) {
            throw new ValidationException("fullName", "Ad soyad en fazla " + MAX_NAME_LENGTH + " karakter olabilir");
        }
        if (name.codePoints().anyMatch(Character::isISOControl)) {
            throw new ValidationException("fullName", "Ad soyad geçersiz karakter içeriyor");
        }
        return name;
    }

    private static void requirePassword(String password) {
        if (password == null || password.isBlank() || password.length() < MIN_PASSWORD
                || password.length() > MAX_PASSWORD) {
            throw new ValidationException("password",
                    "Parola " + MIN_PASSWORD + "-" + MAX_PASSWORD + " karakter olmalı");
        }
    }
}
