package com.veresiyepro.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * docs/requirements.md içindeki tek bir gereksinim.
 *
 * @param text       kuralların tamamı (LLM'e bu metin verilir)
 * @param errorCodes kurallarda geçen hata kodları, ör. NO_DEBT
 */
public record Requirement(String id, String title, String text, Set<String> errorCodes) {

    private static final Pattern SECTION =
            Pattern.compile("^## (FR-\\d+) · (.+?)\\s*$(.*?)(?=^## |\\z)", Pattern.MULTILINE | Pattern.DOTALL);
    private static final Pattern ERROR_CODE = Pattern.compile("\\(`([A-Z][A-Z_]+)`\\)");

    public static List<Requirement> parse(String markdown) {
        List<Requirement> result = new ArrayList<>();
        Matcher section = SECTION.matcher(markdown);
        while (section.find()) {
            Set<String> codes = new TreeSet<>();
            ERROR_CODE.matcher(section.group(3)).results().forEach(code -> codes.add(code.group(1)));
            result.add(new Requirement(section.group(1), section.group(2), section.group(3).strip(), codes));
        }
        if (result.isEmpty()) {
            throw new IllegalArgumentException("Belgede \"## FR-xx · Başlık\" biçiminde gereksinim bulunamadı");
        }
        return result;
    }
}
