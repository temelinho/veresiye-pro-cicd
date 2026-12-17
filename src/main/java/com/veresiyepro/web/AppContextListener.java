package com.veresiyepro.web;

import com.veresiyepro.App;
import com.veresiyepro.db.Database;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.h2.jdbcx.JdbcConnectionPool;

import java.time.Clock;
import java.time.ZoneId;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * Uygulama açılırken veritabanını hazırlar ve servisleri ServletContext'e koyar.
 *
 * <p>Ayarlar (öncelik sırasıyla context init-param, ortam değişkeni):
 * <ul>
 *   <li>veresiye.db.url / VERESIYE_DB_URL - JDBC adresi (varsayılan: bellek içi H2)</li>
 *   <li>veresiye.seed / VERESIYE_SEED_DEMO - "true" ise boş veritabanına örnek kayıtlar ekler</li>
 *   <li>APP_VERSION / RENDER_GIT_COMMIT - /health'te görünen sürüm</li>
 * </ul>
 */
@WebListener
public class AppContextListener implements ServletContextListener {

    public static final String APP_ATTRIBUTE = "veresiye.app";
    private static final Logger LOG = Logger.getLogger(AppContextListener.class.getName());

    private JdbcConnectionPool pool;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext ctx = event.getServletContext();
        String url = firstNonBlank(ctx.getInitParameter("veresiye.db.url"), System.getenv("VERESIYE_DB_URL"),
                Database.DEFAULT_URL);
        String version = firstNonBlank(System.getenv("APP_VERSION"), System.getenv("RENDER_GIT_COMMIT"), "dev");

        pool = Database.createPool(url);
        Database.initSchema(pool);
        App app = App.create(pool, Clock.system(ZoneId.of("Europe/Istanbul")), version);

        if ("true".equalsIgnoreCase(firstNonBlank(ctx.getInitParameter("veresiye.seed"),
                System.getenv("VERESIYE_SEED_DEMO"), "false"))) {
            DemoData.seedIfEmpty(app);
        }
        ctx.setAttribute(APP_ATTRIBUTE, app);
        LOG.info(() -> "Veresiye Pro başlatıldı (sürüm=" + version + ", db=" + url.replaceAll(";.*", "") + ")");
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (pool != null) {
            pool.dispose();
        }
    }

    static String firstNonBlank(String... values) {
        return Stream.of(values).filter(v -> v != null && !v.isBlank()).findFirst().orElse(null);
    }
}
