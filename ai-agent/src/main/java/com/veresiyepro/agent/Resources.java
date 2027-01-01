package com.veresiyepro.agent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Ajanla birlikte paketlenen metin dosyaları. */
final class Resources {

    private Resources() {
    }

    static String text(String name) throws IOException {
        try (var file = Resources.class.getResourceAsStream(name)) {
            return new String(file.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
