package com.veresiyepro.web;

import com.veresiyepro.model.CustomerAccount;
import com.veresiyepro.service.BusinessRuleException;
import com.veresiyepro.service.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Ana sayfa: özet, müşteri listesi/arama ve yeni müşteri formu. */
@WebServlet(urlPatterns = {"", "/customers"})
public class CustomerListServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        show(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            CustomerAccount account = app().customers().register(
                    req.getParameter("fullName"), req.getParameter("phone"), req.getParameter("email"),
                    req.getParameter("creditLimit"));
            flash(req, "success", account.customer().fullName() + " müşteri olarak eklendi.");
            redirect(req, resp, "/");
        } catch (ValidationException e) {
            showWithError(req, resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage(), e.getField());
        } catch (BusinessRuleException e) {
            showWithError(req, resp, HttpServletResponse.SC_CONFLICT, e.getMessage(), e.getCode());
        }
    }

    private void showWithError(HttpServletRequest req, HttpServletResponse resp, int status, String message,
                               String field) throws ServletException, IOException {
        resp.setStatus(status);
        req.setAttribute("error", message);
        req.setAttribute("errorField", field);
        req.setAttribute("form", formValues(req, "fullName", "phone", "email", "creditLimit"));
        show(req, resp);
    }

    private void show(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String q = req.getMethod().equals("GET") ? req.getParameter("q") : null;
        req.setAttribute("q", q);
        req.setAttribute("accounts", app().customers().listAccounts(q));
        req.setAttribute("summary", app().ledger().summary());
        render(req, resp, "customers");
    }
}
