package com.veresiyepro.web;

import com.veresiyepro.App;
import com.veresiyepro.model.Permission;
import com.veresiyepro.model.User;
import com.veresiyepro.service.UserService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

/**
 * FR-16: sayfalar için oturum, REST API için HTTP Basic kimlik doğrulaması ister.
 * FR-20: kullanıcının rolü isteğe yetmiyorsa 403 döner.
 * Sırası önemli olduğundan (önce istek logu) web.xml içinde tanımlıdır.
 */
public class AuthFilter extends HttpFilter {

    static final String SESSION_USER = "user";
    public static final String CURRENT_USER = "currentUser";
    /** Sayfada yapılan değişikliğin başarı mesajı; yoksa değişiklik yapılmamıştır. */
    static final String ACTION_DONE = "actionDone";
    private static final Set<String> RECORD_PARAMETERS = new TreeSet<>(Set.of("customerId", "entryId", "id"));
    private static final Set<String> PUBLIC_PATHS = Set.of("/health", "/login");

    /** Parola özeti bilerek yavaş hesaplanır; her API isteğinde beklememek için doğrulanan bilgi bellekte tutulur. */
    private final Map<String, Verified> verified = new ConcurrentHashMap<>();

    private record Verified(Credentials credentials, String passwordHash) {
    }

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        // getRequestURI yerine getServletPath: konteynerin çözüp sadeleştirdiği yol olduğu için
        // "/static/..;/customers" gibi adreslerle kontrol atlatılamaz
        String path = req.getServletPath();
        if (PUBLIC_PATHS.contains(path) || path.startsWith("/static/")) {
            chain.doFilter(req, resp);
            return;
        }
        boolean api = path.equals("/api");
        if (!AccessRules.SAFE_METHODS.contains(req.getMethod()) && "cross-site".equals(req.getHeader("Sec-Fetch-Site"))) {
            reject(resp, api, HttpServletResponse.SC_FORBIDDEN, "CROSS_SITE_REQUEST",
                    "Başka bir siteden gönderilen istek reddedildi");
            return;
        }
        resp.setHeader("Cache-Control", "no-store");   // çıkıştan sonra "geri" tuşu kayıtları göstermesin
        Optional<User> user = api ? basicAuthUser(req) : sessionUser(req);
        if (user.isEmpty()) {
            if (api) {
                resp.setHeader("WWW-Authenticate", "Basic realm=\"Veresiye Pro\", charset=\"UTF-8\"");
                reject(resp, true, HttpServletResponse.SC_UNAUTHORIZED, "UNAUTHORIZED",
                        "Geçerli kullanıcı adı ve parola gerekli");
            } else {
                resp.sendRedirect(req.getContextPath() + "/login");
            }
            return;
        }
        req.setAttribute(CURRENT_USER, user.get());
        Permission needed = api ? AccessRules.forApi(req.getMethod(), req.getPathInfo())
                : AccessRules.forPage(req.getMethod(), path);
        if (needed != null && !user.get().can(needed)) {
            reject(resp, api, HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN", "Bu işlem için yetkiniz yok");
            return;
        }
        chain.doFilter(req, resp);
        if (needed != null && !AccessRules.SAFE_METHODS.contains(req.getMethod())) {
            recordAction(req, resp, api, user.get(), needed);
        }
    }

    /** FR-24: yalnızca başarılı değişiklikler yazılır. İstek gövdesi yazılmaz, içinde parola olabilir. */
    private void recordAction(HttpServletRequest req, HttpServletResponse resp, boolean api, User user,
                              Permission action) {
        String detail = (String) req.getAttribute(ACTION_DONE);
        boolean done = api ? resp.getStatus() < 300 : detail != null;
        if (!done) {
            return;
        }
        StringBuilder request = new StringBuilder(req.getMethod()).append(' ').append(req.getServletPath());
        if (api) {
            request.append(req.getPathInfo());
        } else {
            for (String name : RECORD_PARAMETERS) {
                if (req.getParameter(name) != null) {
                    request.append(' ').append(name).append('=').append(req.getParameter(name).trim());
                }
            }
        }
        app().audit().recordAction(user, action, request.toString(), detail);
    }

    static boolean isLoggedIn(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session != null && session.getAttribute(SESSION_USER) != null;
    }

    /** Rol değişikliği ve hesap kapatma hemen geçerli olsun diye kullanıcı her istekte yeniden okunur. */
    private Optional<User> sessionUser(HttpServletRequest req) {
        if (!isLoggedIn(req)) {
            return Optional.empty();
        }
        Optional<User> user = users().findActive((String) req.getSession(false).getAttribute(SESSION_USER));
        if (user.isEmpty()) {
            req.getSession(false).invalidate();
        }
        return user;
    }

    private UserService users() {
        return app().users();
    }

    private App app() {
        return (App) getServletContext().getAttribute(AppContextListener.APP_ATTRIBUTE);
    }

    private Optional<User> basicAuthUser(HttpServletRequest req) {
        String header = req.getHeader("Authorization");
        if (header == null || !header.regionMatches(true, 0, "Basic ", 0, 6)) {
            return Optional.empty();
        }
        String decoded;
        try {
            decoded = new String(Base64.getDecoder().decode(header.substring(6).trim()), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
        int colon = decoded.indexOf(':');
        return colon < 0 ? Optional.empty() : authenticate(decoded.substring(0, colon), decoded.substring(colon + 1));
    }

    private Optional<User> authenticate(String username, String password) {
        Verified known = verified.get(username);
        if (known != null && known.credentials().matches(username, password)) {
            Optional<User> user = users().findActive(username);
            // Parola değiştiyse özet de değişir, bellekteki bilgi geçersiz kalır
            if (user.isPresent() && user.get().passwordHash().equals(known.passwordHash())) {
                return user;
            }
        }
        // Bellekteki bilgiyle doğrulanan istekler yeni giriş sayılmaz, kayda yazılmaz
        Optional<User> user = users().authenticate(username, password);
        app().audit().recordLogin(username, true, user.isPresent());
        user.ifPresent(u -> verified.put(username, new Verified(new Credentials(username, password), u.passwordHash())));
        return user;
    }

    private static void reject(HttpServletResponse resp, boolean api, int status, String code, String message)
            throws IOException {
        if (api) {
            Json.write(resp, status, Map.of("error", code, "message", message));
        } else {
            resp.sendError(status);
        }
    }
}
