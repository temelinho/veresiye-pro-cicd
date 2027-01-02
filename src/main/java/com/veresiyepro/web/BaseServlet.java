package com.veresiyepro.web;

import com.veresiyepro.App;
import com.veresiyepro.model.User;
import com.veresiyepro.service.NotFoundException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** HTML sayfaları üreten servlet'ler için ortak yardımcılar. */
abstract class BaseServlet extends HttpServlet {

    protected App app() {
        return (App) getServletContext().getAttribute(AppContextListener.APP_ATTRIBUTE);
    }

    /** İsteği yapan kullanıcı; giriş isteyen sayfalarda her zaman vardır. */
    protected static User currentUser(HttpServletRequest req) {
        return (User) req.getAttribute(AuthFilter.CURRENT_USER);
    }

    protected void render(HttpServletRequest req, HttpServletResponse resp, String view)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute("flash") != null) {
            req.setAttribute("flash", session.getAttribute("flash"));
            session.removeAttribute("flash");
        }
        req.setAttribute("appVersion", app().version());
        app().shop().profile().ifPresent(shop -> req.setAttribute("shopName", shop.shopName()));
        req.getRequestDispatcher("/WEB-INF/views/" + view + ".jsp").forward(req, resp);
    }

    protected void flash(HttpServletRequest req, String type, String message) {
        req.getSession().setAttribute("flash", new Flash(type, message));
        if (type.equals("success")) {
            req.setAttribute(AuthFilter.ACTION_DONE, message);
        }
    }

    protected void redirect(HttpServletRequest req, HttpServletResponse resp, String path) throws IOException {
        resp.sendRedirect(req.getContextPath() + path);
    }

    /** 404 sayfasını, Tomcat'in İngilizce metni yerine kendi mesajımızla gösterir. */
    protected void notFound(HttpServletRequest req, HttpServletResponse resp, NotFoundException e) throws IOException {
        req.setAttribute("notFoundMessage", e.getMessage());
        resp.sendError(HttpServletResponse.SC_NOT_FOUND);
    }

    /** Formda girilen değerleri hata sonrası sayfada yeniden göstermek için. */
    protected Map<String, String> formValues(HttpServletRequest req, String... names) {
        Map<String, String> form = new HashMap<>();
        for (String name : names) {
            form.put(name, req.getParameter(name));
        }
        return form;
    }

    protected static long parseId(String raw) {
        try {
            long id = Long.parseLong(raw == null ? "" : raw.trim());
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException ignored) {
            // aşağıda NotFound fırlatılır
        }
        throw new NotFoundException("Geçersiz kayıt numarası: " + raw);
    }
}
