package com.veresiyepro.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/** FR-16: giriş ekranı. */
@WebServlet("/login")
public class LoginServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (AuthFilter.isLoggedIn(req)) {
            redirect(req, resp, "/");
            return;
        }
        render(req, resp, "login");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String username = req.getParameter("username");
        boolean success = app().users().authenticate(username, req.getParameter("password")).isPresent();
        app().audit().recordLogin(username, false, success);
        if (!success) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            req.setAttribute("error", "Kullanıcı adı veya parola hatalı.");
            req.setAttribute("form", formValues(req, "username"));
            render(req, resp, "login");
            return;
        }
        // Giriş öncesindeki oturum kimliği sürdürülmez (session fixation)
        HttpSession old = req.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        req.getSession(true).setAttribute(AuthFilter.SESSION_USER, username);
        redirect(req, resp, "/");
    }
}
