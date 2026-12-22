package com.veresiyepro.support;

import java.util.Map;

/**
 * Yerel geliştirme sunucusu: {@code .\mvnw.cmd test-compile exec:java}
 *
 * <p>Örnek kayıtlarla ve bellek içi veritabanıyla açılır; kapatılınca veriler silinir.
 */
public final class DevServer {

    private DevServer() {
    }

    public static void main(String[] args) throws Exception {
        int port = Integer.getInteger("port", 8080);
        try (EmbeddedServer server = EmbeddedServer.start(port, Map.of("veresiye.seed", "true"))) {
            System.out.println("Veresiye Pro hazır: " + server.baseUrl());
            server.await();
        }
    }
}
