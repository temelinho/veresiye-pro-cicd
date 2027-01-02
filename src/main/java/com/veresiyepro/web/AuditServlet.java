package com.veresiyepro.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** FR-24: son işlemler ve giriş denemeleri. */
@WebServlet("/audit")
public class AuditServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("actions", app().audit().latestActions());
        req.setAttribute("logins", app().audit().latestLogins());
        render(req, resp, "audit");
    }
}
