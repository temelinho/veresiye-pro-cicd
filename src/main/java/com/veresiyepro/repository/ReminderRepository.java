package com.veresiyepro.repository;

import com.veresiyepro.model.Reminder;
import com.veresiyepro.model.ReminderTemplate;

import java.util.List;
import java.util.Optional;

/** Hatırlatma şablonu (en fazla bir tane) ve gönderilmiş hatırlatmalar. */
public interface ReminderRepository {

    Optional<ReminderTemplate> findTemplate();

    /** Kayıt yoksa ekler, varsa değiştirir. */
    void saveTemplate(ReminderTemplate template);

    Reminder save(Reminder reminder);

    /** Gönderilenler yeniden eskiye sıralı. */
    List<Reminder> findByCustomerId(long customerId);
}
