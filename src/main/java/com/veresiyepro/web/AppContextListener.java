package com.veresiyepro.web;

import com.veresiyepro.App;
import com.veresiyepro.db.Database;
import com.veresiyepro.service.MailSender;
import com.veresiyepro.service.ResendMailSender;
import com.veresiyepro.service.SimulatedMailSender;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.h2.jdbcx.JdbcConnectionPool;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * Uygulama açılırken veritabanını hazırlar ve servisleri ServletContext'e koyar.
 *
 * <p>Ayarlar (öncelik sırasıyla context init-param, ortam değişkeni):
 * <ul>
 *   <li>veresiye.db.url / VERESIYE_DB_URL - JDBC adresi (varsayılan: bellek içi H2)</li>
 *   <li>veresiye.user / VERESIYE_USER - yönetici hesabının kullanıcı adı (varsayılan: esnaf)</li>
 *   <li>veresiye.password / VERESIYE_PASSWORD - yönetici parolası; zorunlu, yoksa uygulama açılmaz</li>
 *   <li>veresiye.seed / VERESIYE_SEED_DEMO - "true" ise boş veritabanına örnek kayıtlar ekler</li>
 *   <li>VERESIYE_SECURE_COOKIE - "true" ise oturum çerezi yalnızca HTTPS ile gönderilir</li>
 *   <li>VERESIYE_MAIL_API_KEY ve VERESIYE_MAIL_FROM - Resend anahtarı ve doğrulanmış gönderen adresi; ikisi
 *       birden tanımlı değilse uygulama deneme modunda çalışır ve mail göndermez</li>
 *   <li>APP_VERSION - /health'te görünen sürüm</li>
 * </ul>
 */
@WebListener
public class AppContextListener implements ServletContextListener {

    public static final String APP_ATTRIBUTE = "veresiye.app";
    private static final String DEFAULT_USER = "esnaf";
    private static final Logger LOG = Logger.getLogger(AppContextListener.class.getName());

    private JdbcConnectionPool pool;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext ctx = event.getServletContext();
        String url = firstNonBlank(ctx.getInitParameter("veresiye.db.url"), System.getenv("VERESIYE_DB_URL"),
                Database.DEFAULT_URL);
        String version = firstNonBlank(System.getenv("APP_VERSION"), "dev");

        String password = requirePassword(ctx);
        // Çerez başka sitelerden gelen form gönderimlerine eklenmez (CSRF)
        ctx.getSessionCookieConfig().setAttribute("SameSite", "Lax");
        // HTTPS sunucunun önünde çözülür; Tomcat isteği HTTP gördüğü için bunu kendisi anlayamaz
        ctx.getSessionCookieConfig().setSecure("true".equalsIgnoreCase(System.getenv("VERESIYE_SECURE_COOKIE")));

        pool = Database.createPool(url);
        Database.initSchema(pool);
        // Veritabanı zamanı mikrosaniyeye kadar saklar; saat daha hassas olursa kayıt anında dönen
        // değer, sonradan okunan değerden farklı olur
        Clock clock = Clock.tick(Clock.system(ZoneId.of("Europe/Istanbul")), Duration.ofNanos(1_000));
        App app = App.create(pool, clock, mailSender(), version);

        app.users().ensureAdmin(firstNonBlank(ctx.getInitParameter("veresiye.user"), System.getenv("VERESIYE_USER"),
                DEFAULT_USER), password);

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

    private static MailSender mailSender() {
        String apiKey = firstNonBlank(System.getenv("VERESIYE_MAIL_API_KEY"));
        String from = firstNonBlank(System.getenv("VERESIYE_MAIL_FROM"));
        if (apiKey == null || from == null) {
            if (apiKey != null || from != null) {
                LOG.warning("VERESIYE_MAIL_API_KEY ve VERESIYE_MAIL_FROM birlikte tanımlanmalı; deneme modu açık");
            }
            return new SimulatedMailSender();
        }
        return new ResendMailSender(ResendMailSender.DEFAULT_URL, apiKey.strip(), from.strip());
    }

    private static String requirePassword(ServletContext ctx) {
        String password = firstNonBlank(ctx.getInitParameter("veresiye.password"),
                System.getenv("VERESIYE_PASSWORD"));
        if (password == null) {
            throw new IllegalStateException("VERESIYE_PASSWORD ortam değişkeni tanımlı değil; uygulama parolasız açılmaz");
        }
        return password;
    }

    static String firstNonBlank(String... values) {
        return Stream.of(values).filter(v -> v != null && !v.isBlank()).findFirst().orElse(null);
    }
}
