package com.veresiyepro.web;

import com.veresiyepro.service.NotFoundException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Müşteri hesap kartı: bakiye, limit, hareket geçmişi ve yeni hareket formu. */
@WebServlet("/customers/detail")
public class CustomerDetailServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            show(req, resp, parseId(req.getParameter("id")));
        } catch (NotFoundException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
        }
    }

    static void populate(BaseServlet servlet, HttpServletRequest req, long id) {
        req.setAttribute("account", servlet.app().customers().getAccount(id));
        req.setAttribute("entries", servlet.app().ledger().history(id));
    }

    private void show(HttpServletRequest req, HttpServletResponse resp, long id) throws ServletException, IOException {
        populate(this, req, id);
        render(req, resp, "customer-detail");
    }
}
