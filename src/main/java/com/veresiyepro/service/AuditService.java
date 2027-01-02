package com.veresiyepro.service;

import com.veresiyepro.model.AuditRecord;
import com.veresiyepro.model.LoginRecord;
import com.veresiyepro.model.Permission;
import com.veresiyepro.model.User;
import com.veresiyepro.repository.AuditRepository;
import com.veresiyepro.repository.UserRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/** İşlem ve giriş kayıtları (FR-24). Kayıt yazılamazsa kullanıcının işlemi engellenmez, hata loga düşer. */
public class AuditService {

    /** Ekranda ve API'de gösterilen en yeni kayıt sayısı. */
    public static final int LIMIT = 100;
    static final int MAX_TEXT = 300;
    private static final Logger LOG = Logger.getLogger(AuditService.class.getName());

    private final AuditRepository audit;
    private final UserRepository users;
    private final Clock clock;

    public AuditService(AuditRepository audit, UserRepository users, Clock clock) {
        this.audit = audit;
        this.users = users;
        this.clock = clock;
    }

    public void recordAction(User user, Permission action, String request, String detail) {
        try {
            audit.save(new AuditRecord(null, user.username(), action, shorten(request), shorten(detail),
                    LocalDateTime.now(clock)));
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "İşlem kaydı yazılamadı", e);
        }
    }

    public void recordLogin(String username, boolean api, boolean success) {
        try {
            String known = username == null ? null : users.findByUsername(username).map(User::username).orElse(null);
            audit.save(new LoginRecord(null, known, api, success, LocalDateTime.now(clock)));
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Giriş kaydı yazılamadı", e);
        }
    }

    public List<AuditRecord> latestActions() {
        return audit.findLatestActions(LIMIT);
    }

    public List<LoginRecord> latestLogins() {
        return audit.findLatestLogins(LIMIT);
    }

    private static String shorten(String text) {
        return text == null || text.length() <= MAX_TEXT ? text : text.substring(0, MAX_TEXT - 1) + "…";
    }
}
