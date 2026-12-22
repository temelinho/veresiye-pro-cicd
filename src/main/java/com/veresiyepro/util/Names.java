package com.veresiyepro.util;

import com.veresiyepro.service.ValidationException;

import java.util.Locale;

/** Müşteri adı doğrulama ve Türkçe'ye uygun arama yardımcıları. */
public final class Names {

    public static final int MIN_LENGTH = 2;
    public static final int MAX_LENGTH = 100;
    public static final Locale TR = Locale.forLanguageTag("tr-TR");

    private Names() {
    }

    /** Baştaki/sondaki boşlukları atar, çoklu boşlukları teke indirir ve kuralları uygular. */
    public static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("fullName", "Müşteri adı boş olamaz");
        }
        String name = raw.trim().replaceAll("\\s+", " ");
        if (name.length() < MIN_LENGTH || name.length() > MAX_LENGTH) {
            throw new ValidationException("fullName",
                    "Müşteri adı " + MIN_LENGTH + "-" + MAX_LENGTH + " karakter arasında olmalı");
        }
        if (name.codePoints().anyMatch(Character::isISOControl)) {
            throw new ValidationException("fullName", "Müşteri adı geçersiz karakter içeriyor");
        }
        long letters = name.codePoints().filter(Character::isLetter).count();
        if (letters < MIN_LENGTH) {
            throw new ValidationException("fullName", "Müşteri adı en az 2 harf içermeli");
        }
        return name;
    }

    /** Türkçe büyük/küçük harf kurallarıyla (I/ı, İ/i) "içerir" kontrolü. */
    public static boolean containsIgnoreCase(String text, String query) {
        if (query == null || query.isBlank()) {
            return true;
        }
        if (text == null) {
            return false;
        }
        return text.toLowerCase(TR).contains(query.trim().toLowerCase(TR));
    }
}
