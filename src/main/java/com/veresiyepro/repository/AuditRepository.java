package com.veresiyepro.repository;

import com.veresiyepro.model.AuditRecord;
import com.veresiyepro.model.LoginRecord;

import java.util.List;

/** İşlem ve giriş kayıtları; eklenir ve okunur, değiştirilmez. */
public interface AuditRepository {

    void save(AuditRecord audit);

    void save(LoginRecord login);

    /** En yeni {@code limit} işlem, yeniden eskiye. */
    List<AuditRecord> findLatestActions(int limit);

    /** En yeni {@code limit} giriş denemesi, yeniden eskiye. */
    List<LoginRecord> findLatestLogins(int limit);
}
