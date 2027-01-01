package com.veresiyepro.agent;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.IntNode;
import com.fasterxml.jackson.databind.node.MissingNode;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Senaryoları çalışan uygulamaya gerçek HTTP istekleriyle uygular. */
public final class ScenarioRunner {

    private static final Pattern VARIABLE = Pattern.compile("\\$\\{(\\w+)}");

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final URI baseUrl;
    private final String authorization;

    public ScenarioRunner(URI baseUrl, String user, String password) {
        // Ajan kayıt ekleyip siler; yanlışlıkla canlı ortama yöneltilmesin
        if (!List.of("localhost", "127.0.0.1").contains(baseUrl.getHost())) {
            throw new IllegalArgumentException("Ajan yalnızca yerelde çalışan uygulamayı test eder: " + baseUrl);
        }
        this.baseUrl = baseUrl;
        this.authorization = "Basic " + Base64.getEncoder()
                .encodeToString((user + ":" + password).getBytes(StandardCharsets.UTF_8));
    }

    /** Uygulama hazır olana kadar bekler. */
    public void waitUntilReady(Duration limit) throws IOException, InterruptedException {
        long end = System.nanoTime() + limit.toNanos();
        while (true) {
            try {
                if (send("GET", "/health", null).statusCode() == 200) {
                    return;
                }
            } catch (IOException e) {
                // henüz açılmadı
            }
            if (System.nanoTime() > end) {
                throw new IOException("Uygulamaya ulaşılamadı: " + baseUrl);
            }
            Thread.sleep(500);
        }
    }

    /** İlk uyuşmazlıkta durur; sonraki adımlar genellikle öncekine bağlıdır. */
    public ScenarioResult run(Scenario scenario) throws InterruptedException {
        Map<String, String> variables = new HashMap<>();
        List<String> exchanges = new ArrayList<>();
        int number = 0;
        for (Scenario.Step step : scenario.steps()) {
            number++;
            String problem;
            boolean crashed = false;
            try {
                String path = fill(step.path(), variables);
                String body = step.body() == null ? null : fill(step.body().toString(), variables);
                HttpResponse<String> response = send(step.method(), path, body);
                int status = response.statusCode();
                exchanges.add(step.method() + " " + path + (body == null ? "" : " " + body)
                        + "\n  → " + status + " " + response.body());
                crashed = status == 500 || status > 500 && status != step.status();
                JsonNode json = parse(response.body());
                problem = mismatch(step, status, json, variables);
                if (problem == null) {
                    for (var save : step.save().entrySet()) {
                        variables.put(save.getKey(), field(json, save.getValue()).asText());
                    }
                }
            } catch (ConnectException e) {
                problem = "Uygulamaya bağlanılamadı";   // bu hatanın mesajı boştur
                crashed = true;
            } catch (IOException | IllegalArgumentException e) {
                problem = "İstek tamamlanamadı: " + e.getMessage();
            }
            if (problem != null) {
                return new ScenarioResult(scenario, exchanges, number + ". adım: " + problem, crashed, "");
            }
        }
        return new ScenarioResult(scenario, exchanges, null, false, "");
    }

    private HttpResponse<String> send(String method, String path, String body)
            throws IOException, InterruptedException {
        return http.send(HttpRequest.newBuilder(baseUrl.resolve(path))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", authorization)
                .header("Content-Type", "application/json")
                .method(method, body == null ? BodyPublishers.noBody() : BodyPublishers.ofString(body))
                .build(), BodyHandlers.ofString());
    }

    /** @return uyuşmazlığın açıklaması, her şey beklendiği gibiyse null */
    private static String mismatch(Scenario.Step step, int status, JsonNode json, Map<String, String> variables)
            throws JsonProcessingException {
        if (status != step.status()) {
            return "beklenen durum " + step.status() + ", gelen " + status;
        }
        for (var expected : step.expect().entrySet()) {
            String template = expected.getValue().toString();
            JsonNode value = Scenario.JSON.readTree(fill(template, variables));
            JsonNode actual = field(json, expected.getKey());
            // "${musteri}" metin olarak yazılır ama yanıttaki karşılığı sayı olabilir
            boolean sameText = template.contains("${") && actual.isValueNode()
                    && value.asText().equals(actual.asText());
            if (!sameText && !same(value, actual)) {
                return "`" + expected.getKey() + "` için beklenen " + value + ", gelen "
                        + (actual.isMissingNode() ? "yok" : actual);
            }
        }
        for (String path : step.save().values()) {
            if (!field(json, path).isValueNode() || field(json, path).isNull()) {
                return "yanıtta `" + path + "` alanı yok";
            }
        }
        return null;
    }

    private static boolean same(JsonNode expected, JsonNode actual) {
        return expected.isNumber() && actual.isNumber()
                ? expected.decimalValue().compareTo(actual.decimalValue()) == 0   // 100 ile 100.00 aynıdır
                : expected.equals(actual);
    }

    private static JsonNode field(JsonNode json, String path) {
        if (json.isArray() && path.equals("length")) {
            return IntNode.valueOf(json.size());
        }
        return json.at("/" + path.replace('.', '/'));
    }

    private static JsonNode parse(String body) throws IOException {
        return body.isBlank() ? MissingNode.getInstance() : Scenario.JSON.readTree(body);
    }

    private static String fill(String text, Map<String, String> variables) {
        return VARIABLE.matcher(text).replaceAll(match -> {
            String value = variables.get(match.group(1));
            if (value == null) {
                throw new IllegalArgumentException("Tanımsız değişken: " + match.group(1));
            }
            return Matcher.quoteReplacement(value);
        });
    }
}
