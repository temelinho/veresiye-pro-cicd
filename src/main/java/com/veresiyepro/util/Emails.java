package com.veresiyepro.util;

import com.veresiyepro.service.ValidationException;

import java.util.Locale;
import java.util.regex.Pattern;

/** E-posta adresi doğrulama. */
public final class Emails {

    public static final int MAX_LENGTH = 254;
    private static final String LOCAL_PART = "[A-Za-z0-9_%+-]+(\\.[A-Za-z0-9_%+-]+)*";
    private static final String DOMAIN = "([A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?\\.)+[A-Za-z]{2,}";
    private static final Pattern ADDRESS = Pattern.compile(LOCAL_PART + "@" + DOMAIN);

    private Emails() {
    }

    /**
     * @return küçük harfe çevrilmiş adres; girdi boşsa null (e-posta zorunlu değildir)
     * @throws ValidationException adres geçerli değilse
     */
    public static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String address = raw.trim();
        if (address.length() > MAX_LENGTH || !ADDRESS.matcher(address).matches()) {
            throw new ValidationException("email", "E-posta ad@ornek.com biçiminde geçerli bir adres olmalı");
        }
        return address.toLowerCase(Locale.ROOT);
    }
}
