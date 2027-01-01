package com.veresiyepro.agent;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Sırayla gönderilen API isteklerinden oluşan test senaryosu. Kod değil veridir; JSON olarak yazılır.
 * Kurallara uymayan senaryo oluşturulamaz, böylece izin verilmeyen bir adrese istek gönderilmez.
 */
public record Scenario(String requirement, String title, List<Step> steps) {

    static final ObjectMapper JSON = new ObjectMapper().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);

    private static final Set<String> METHODS = Set.of("GET", "POST", "PUT", "DELETE");
    private static final Pattern PATH = Pattern.compile("/health|/api/[A-Za-z0-9/?=&%+_${}-]+");

    /**
     * @param body   istek gövdesi; yoksa null
     * @param status beklenen HTTP durumu
     * @param expect yanıtta beklenen alanlar, ör. {@code "entry.id": 5}; {@code length} dizinin eleman sayısıdır
     * @param save   sonraki adımlarda <code>${ad}</code> ile kullanılacak yanıt alanları
     */
    public record Step(String method, String path, JsonNode body, int status,
                       Map<String, JsonNode> expect, Map<String, String> save) {

        public Step {
            require(method != null && METHODS.contains(method), "İzin verilmeyen metot: " + method);
            require(path != null && PATH.matcher(path).matches(), "İzin verilmeyen adres: " + path);
            require(status >= 200 && status <= 599, "Geçersiz beklenen durum: " + status);
            expect = expect == null ? Map.of() : expect;
            save = save == null ? Map.of() : save;
        }
    }

    public Scenario {
        require(requirement != null && requirement.matches("FR-\\d+"), "Geçersiz gereksinim: " + requirement);
        require(title != null && !title.isBlank(), "Senaryonun başlığı yok");
        require(steps != null && !steps.isEmpty(), "Senaryonun adımı yok: " + title);
    }

    /** Elle yazılmış, sonucu kesin bilinen senaryolar. */
    public static List<Scenario> fixed() throws IOException {
        try (var file = Scenario.class.getResourceAsStream("/sabit-senaryolar.json")) {
            return List.of(JSON.readValue(file, Scenario[].class));
        }
    }

    private static void require(boolean valid, String message) {
        if (!valid) {
            throw new IllegalArgumentException(message);
        }
    }
}
