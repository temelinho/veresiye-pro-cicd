package com.veresiyepro.util;

import com.veresiyepro.service.ValidationException;

import java.util.regex.Pattern;

/** Türkiye cep telefonu numaralarını 05XXXXXXXXX biçimine normalleştirir. */
public final class PhoneNumbers {

    private static final Pattern MOBILE = Pattern.compile("05\\d{9}");

    private PhoneNumbers() {
    }

    /**
     * @return normalleştirilmiş numara; girdi boşsa null (telefon zorunlu değildir)
     * @throws ValidationException numara geçerli bir cep telefonu değilse
     */
    public static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String digits = raw.trim().replaceAll("[\\s\\-()]", "");
        if (digits.startsWith("+90")) {
            digits = "0" + digits.substring(3);
        } else if (digits.startsWith("90") && digits.length() == 12) {
            digits = "0" + digits.substring(2);
        } else if (digits.startsWith("5") && digits.length() == 10) {
            digits = "0" + digits;
        }
        if (!MOBILE.matcher(digits).matches()) {
            throw new ValidationException("phone", "Telefon 05XX XXX XX XX biçiminde bir cep numarası olmalı");
        }
        return digits;
    }
}
