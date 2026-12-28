package com.veresiyepro.model;

/** Dükkân sahibinin belirlediği hatırlatma metni; {müşteri} ve {borç} gibi alanlar içerebilir (FR-19). */
public record ReminderTemplate(String subject, String body) {
}
