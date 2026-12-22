package com.veresiyepro.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Her isteği tek satır loglar. AI test ajanı hata analizinde bu logları okur.
 * Örnek: "HTTP POST /api/customers/3/entries -> 409 (4 ms)"
 */
@WebFilter("/*")
public class RequestLogFilter extends HttpFilter {

    private static final Logger LOG = Logger.getLogger("veresiye.http");

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        String uri = req.getRequestURI();
        if (uri.contains("/static/")) {
            chain.doFilter(req, resp);
            return;
        }
        long start = System.nanoTime();
        boolean completed = false;
        try {
            chain.doFilter(req, resp);
            completed = true;
        } finally {
            long ms = (System.nanoTime() - start) / 1_000_000;
            // Yakalanmayan istisnada durum kodunu konteyner daha sonra 500 yapar
            int status = completed ? resp.getStatus() : HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
            String query = req.getQueryString() == null ? "" : "?" + req.getQueryString();
            LOG.log(status >= 500 ? Level.SEVERE : Level.INFO,
                    "HTTP {0} {1}{2} -> {3} ({4} ms)",
                    new Object[]{req.getMethod(), uri, query, String.valueOf(status), String.valueOf(ms)});
        }
    }
}
