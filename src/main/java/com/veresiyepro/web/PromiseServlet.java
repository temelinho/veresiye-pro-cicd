package com.veresiyepro.web;

import com.veresiyepro.service.BusinessRuleException;
import com.veresiyepro.service.NotFoundException;
import com.veresiyepro.service.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** FR-23: müşteriden ödeme sözü alma. */
@WebServlet("/promises/new")
public class PromiseServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            show(req, resp, parseId(req.getParameter("customerId")));
        } catch (NotFoundException e) {
            notFound(req, resp, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            long customerId = parseId(req.getParameter("customerId"));
            try {
                app().promises().promise(customerId, req.getParameter("dueDate"), req.getParameter("amount"));
                flash(req, "success", "Ödeme sözü kaydedildi.");
                redirect(req, resp, "/customers/detail?id=" + customerId);
            } catch (ValidationException e) {
                showWithError(req, resp, customerId, HttpServletResponse.SC_BAD_REQUEST, e.getMessage(), e.getField());
            } catch (BusinessRuleException e) {
                showWithError(req, resp, customerId, HttpServletResponse.SC_CONFLICT, e.getMessage(), e.getCode());
            }
        } catch (NotFoundException e) {
            notFound(req, resp, e);
        }
    }

    private void showWithError(HttpServletRequest req, HttpServletResponse resp, long customerId, int status,
                               String message, String field) throws ServletException, IOException {
        resp.setStatus(status);
        req.setAttribute("error", message);
        req.setAttribute("errorField", field);
        req.setAttribute("form", formValues(req, "dueDate", "amount"));
        show(req, resp, customerId);
    }

    private void show(HttpServletRequest req, HttpServletResponse resp, long customerId)
            throws ServletException, IOException {
        req.setAttribute("account", app().customers().getAccount(customerId));
        render(req, resp, "promise-new");
    }
}
