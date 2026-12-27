package com.veresiyepro.web;

import com.veresiyepro.model.Customer;
import com.veresiyepro.service.BusinessRuleException;
import com.veresiyepro.service.NotFoundException;
import com.veresiyepro.service.ValidationException;
import com.veresiyepro.util.Money;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** FR-13: müşterinin adını, telefonunu, e-postasını ve veresiye limitini düzenleme. */
@WebServlet("/customers/edit")
public class CustomerEditServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            long id = parseId(req.getParameter("id"));
            Customer customer = app().customers().getAccount(id).customer();
            Map<String, String> form = new HashMap<>();
            form.put("fullName", customer.fullName());
            form.put("phone", customer.phone());
            form.put("email", customer.email());
            form.put("creditLimit", customer.hasCreditLimit() ? Money.formatPlain(customer.creditLimit()) : "");
            show(req, resp, id, form);
        } catch (NotFoundException e) {
            notFound(req, resp, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            long id = parseId(req.getParameter("id"));
            try {
                app().customers().update(id, req.getParameter("fullName"), req.getParameter("phone"),
                        req.getParameter("email"), req.getParameter("creditLimit"));
                flash(req, "success", "Müşteri bilgileri güncellendi.");
                redirect(req, resp, "/customers/detail?id=" + id);
            } catch (ValidationException e) {
                showWithError(req, resp, id, HttpServletResponse.SC_BAD_REQUEST, e.getMessage(), e.getField());
            } catch (BusinessRuleException e) {
                showWithError(req, resp, id, HttpServletResponse.SC_CONFLICT, e.getMessage(), e.getCode());
            }
        } catch (NotFoundException e) {
            notFound(req, resp, e);
        }
    }

    private void showWithError(HttpServletRequest req, HttpServletResponse resp, long id, int status, String message,
                               String field) throws ServletException, IOException {
        resp.setStatus(status);
        req.setAttribute("error", message);
        req.setAttribute("errorField", field);
        show(req, resp, id, formValues(req, "fullName", "phone", "email", "creditLimit"));
    }

    private void show(HttpServletRequest req, HttpServletResponse resp, long id, Map<String, String> form)
            throws ServletException, IOException {
        req.setAttribute("account", app().customers().getAccount(id));
        req.setAttribute("form", form);
        render(req, resp, "customer-edit");
    }
}
