package com.veresiyepro.support;

import java.util.Map;

/**
 * Integration ve E2E testlerinin paylaştığı sunucu: gömülü Tomcat ve boş bir H2 veritabanı.
 * Açılması yavaş olduğu için bir kez başlatılır. Testler kendi müşterilerini oluşturur, birbirinin verisine güvenmez.
 */
public final class TestServer {

    /** Yalnızca testlerde kullanılan uydurma bilgiler. */
    public static final String USER = "test-esnaf";
    public static final String PASSWORD = "Test-parolasi-ş1";

    private static EmbeddedServer server;

    private TestServer() {
    }

    public static synchronized String baseUrl() {
        if (server == null) {
            try {
                server = EmbeddedServer.start(0, Map.of(
                        "veresiye.db.url", TestDatabase.newUrl(),
                        "veresiye.user", USER,
                        "veresiye.password", PASSWORD,
                        "veresiye.seed", "false"));
            } catch (Exception e) {
                throw new IllegalStateException("Test sunucusu başlatılamadı", e);
            }
        }
        return server.baseUrl();
    }
}
