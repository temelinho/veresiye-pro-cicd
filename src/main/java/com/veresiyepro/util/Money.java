package com.veresiyepro.util;

import com.veresiyepro.service.ValidationException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Para tutarlarını ayrıştırır ve biçimlendirir.
 *
 * <p>Esnafın alışık olduğu Türkçe yazımı destekler:
 * "1.250,50" = 1250.50, "250,5" = 250.50, "1.250" = 1250.00.
 * Ayrıca "1250.50" ve "1,250.50" gibi yazımlar da kabul edilir.
 */
public final class Money {

    public static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000.00");
    private static final Locale TR = Locale.forLanguageTag("tr-TR");
    private static final Pattern PLAIN_NUMBER = Pattern.compile("\\d+(\\.\\d+)?");
    private static final Pattern DOT_THOUSANDS = Pattern.compile("[1-9]\\d{0,2}(\\.\\d{3})+");

    private Money() {
    }

    /** Sıfırdan büyük bir tutar bekler (borç / tahsilat tutarı). */
    public static BigDecimal parseAmount(String raw, String field) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException(field, "Tutar boş olamaz");
        }
        BigDecimal value = parse(raw, field);
        if (value.signum() <= 0) {
            throw new ValidationException(field, "Tutar sıfırdan büyük olmalı");
        }
        return value;
    }

    /** Boş bırakılabilen, sıfır veya pozitif tutar (veresiye limiti). Boş ise 0 döner. */
    public static BigDecimal parseOptional(String raw, String field) {
        if (raw == null || raw.isBlank()) {
            return BigDecimal.ZERO.setScale(2);
        }
        return parse(raw, field);
    }

    private static BigDecimal parse(String raw, String field) {
        String s = raw.trim()
                .replace("₺", "")
                .replace("TL", "")
                .replace("tl", "")
                .replace(" ", "")
                .replace(" ", "");
        if (s.startsWith("-")) {
            throw new ValidationException(field, "Tutar negatif olamaz");
        }
        if (s.startsWith("+")) {
            s = s.substring(1);
        }
        String normalized = normalizeSeparators(s);
        if (normalized == null || !PLAIN_NUMBER.matcher(normalized).matches()) {
            throw new ValidationException(field, "Geçersiz tutar: " + raw.trim());
        }
        BigDecimal value = new BigDecimal(normalized).stripTrailingZeros();
        if (value.scale() > 2) {
            throw new ValidationException(field, "Tutar en fazla 2 ondalık basamak içerebilir");
        }
        if (value.compareTo(MAX_AMOUNT) > 0) {
            throw new ValidationException(field, "Tutar en fazla " + format(MAX_AMOUNT) + " olabilir");
        }
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }

    /** Ayraçları "1234.56" biçimine çevirir; anlamlandırılamazsa null döner. */
    static String normalizeSeparators(String s) {
        int lastDot = s.lastIndexOf('.');
        int lastComma = s.lastIndexOf(',');
        if (lastDot >= 0 && lastComma >= 0) {
            if (lastComma > lastDot) {
                return s.replace(".", "").replace(',', '.');   // 1.250,50
            }
            return s.replace(",", "");                          // 1,250.50
        }
        if (lastComma >= 0) {
            if (s.indexOf(',') != lastComma) {
                return null;                                    // 1,2,3
            }
            return s.replace(',', '.');                         // 250,50
        }
        if (lastDot >= 0 && DOT_THOUSANDS.matcher(s).matches()) {
            return s.replace(".", "");                          // 1.250 / 1.250.000
        }
        if (lastDot >= 0 && s.indexOf('.') != lastDot) {
            return null;                                        // 1.2.3
        }
        return s;
    }

    /** 1250.5 -> "1.250,50 ₺" */
    public static String format(BigDecimal amount) {
        return formatPlain(amount) + " ₺";
    }

    /** 1250.5 -> "1.250,50"; form alanlarında kullanılır, {@link #parseOptional} ile geri okunabilir. */
    public static String formatPlain(BigDecimal amount) {
        return new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(TR)).format(amount);
    }
}
