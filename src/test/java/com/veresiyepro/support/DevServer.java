package com.veresiyepro.support;

import java.util.Map;

/**
 * Yerel geliştirme sunucusu: {@code .\mvnw.cmd test-compile exec:java}
 *
 * <p>Örnek kayıtlarla ve bellek içi veritabanıyla açılır; kapatılınca veriler silinir.
 * AI test ajanı için örnek kayıtsız açmak: {@code -Dseed=false}
 * Giriş: {@value #USER} / {@value #PASSWORD} (yalnızca yerel geliştirme için).
 */
public final class DevServer {

    static final String USER = "esnaf";
    static final String PASSWORD = "gelistirme";

    private DevServer() {
    }

    public static void main(String[] args) throws Exception {
        int port = Integer.getInteger("port", 8080);
        try (EmbeddedServer server = EmbeddedServer.start(port, Map.of(
                "veresiye.seed", System.getProperty("seed", "true"),
                "veresiye.user", USER,
                "veresiye.password", PASSWORD))) {
            System.out.println("Veresiye Pro hazır: " + server.baseUrl()
                    + "  (giriş: " + USER + " / " + PASSWORD + ")");
            server.await();
        }
    }
}
