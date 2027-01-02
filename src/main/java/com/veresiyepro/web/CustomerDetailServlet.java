package com.veresiyepro.web;

import com.veresiyepro.model.Sale;
import com.veresiyepro.service.NotFoundException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.stream.Collectors;

/** Müşteri hesap kartı: bakiye, limit, hareket geçmişi ve yeni hareket formu. */
@WebServlet("/customers/detail")
public class CustomerDetailServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            show(req, resp, parseId(req.getParameter("id")));
        } catch (NotFoundException e) {
            notFound(req, resp, e);
        }
    }

    static void populate(BaseServlet servlet, HttpServletRequest req, long id) {
        req.setAttribute("account", servlet.app().customers().getAccount(id));
        req.setAttribute("entries", servlet.app().ledger().history(id));
        // Satıştan gelen hareketler fişe bağlanır: hareket no -> satış no
        req.setAttribute("saleIds", servlet.app().sales().history(id).stream()
                .collect(Collectors.toMap(Sale::entryId, Sale::id)));
        servlet.app().promises().openPromise(id).ifPresent(p -> req.setAttribute("openPromise", p));
        servlet.app().reminders().history(id).stream().findFirst()
                .ifPresent(last -> req.setAttribute("lastReminder", last));
    }

    private void show(HttpServletRequest req, HttpServletResponse resp, long id) throws ServletException, IOException {
        populate(this, req, id);
        render(req, resp, "customer-detail");
    }
}
