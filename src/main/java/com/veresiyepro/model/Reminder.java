package com.veresiyepro.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Müşteriye gönderilmiş borç hatırlatması (FR-19).
 *
 * @param simulated deneme modunda "gönderildiyse" true; gerçekte mail çıkmamıştır
 */
public record Reminder(Long id, long customerId, String email, String subject, String body,
                       LocalDateTime sentAt, boolean simulated) {

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    public Reminder withId(long newId) {
        return new Reminder(newId, customerId, email, subject, body, sentAt, simulated);
    }

    /** Ekranda gösterim için: 17.12.2026 14:05 */
    public String getSentAtText() {
        return sentAt.format(DISPLAY);
    }

    public boolean getSimulated() { return simulated; }
}
