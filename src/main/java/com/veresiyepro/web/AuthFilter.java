package com.veresiyepro.web;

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
import java.util.Set;

/**
 * FR-16: sayfalar için oturum, REST API için HTTP Basic kimlik doğrulaması ister.
 * Sırası önemli olduğundan (önce istek logu) web.xml içinde tanımlıdır.
 */
public class AuthFilter extends HttpFilter {

    static final String SESSION_USER = "user";
    private static final Set<String> PUBLIC_PATHS = Set.of("/health", "/login");
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS");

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
        if (!SAFE_METHODS.contains(req.getMethod()) && "cross-site".equals(req.getHeader("Sec-Fetch-Site"))) {
            reject(resp, api, HttpServletResponse.SC_FORBIDDEN, "CROSS_SITE_REQUEST",
                    "Başka bir siteden gönderilen istek reddedildi");
            return;
        }
        resp.setHeader("Cache-Control", "no-store");   // çıkıştan sonra "geri" tuşu kayıtları göstermesin
        if (api) {
            if (hasValidBasicAuth(req)) {
                chain.doFilter(req, resp);
            } else {
                resp.setHeader("WWW-Authenticate", "Basic realm=\"Veresiye Pro\", charset=\"UTF-8\"");
                reject(resp, true, HttpServletResponse.SC_UNAUTHORIZED, "UNAUTHORIZED",
                        "Geçerli kullanıcı adı ve parola gerekli");
            }
        } else if (isLoggedIn(req)) {
            chain.doFilter(req, resp);
        } else {
            resp.sendRedirect(req.getContextPath() + "/login");
        }
    }

    static boolean isLoggedIn(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session != null && session.getAttribute(SESSION_USER) != null;
    }

    private boolean hasValidBasicAuth(HttpServletRequest req) {
        String header = req.getHeader("Authorization");
        if (header == null || !header.regionMatches(true, 0, "Basic ", 0, 6)) {
            return false;
        }
        String decoded;
        try {
            decoded = new String(Base64.getDecoder().decode(header.substring(6).trim()), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return false;
        }
        int colon = decoded.indexOf(':');
        Credentials credentials = (Credentials) getServletContext().getAttribute(Credentials.CONTEXT_ATTRIBUTE);
        return colon >= 0 && credentials.matches(decoded.substring(0, colon), decoded.substring(colon + 1));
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
