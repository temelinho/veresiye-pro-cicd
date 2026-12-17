package com.veresiyepro.web;

import com.veresiyepro.service.BusinessRuleException;
import com.veresiyepro.service.NotFoundException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Müşteri silme (yalnızca bakiyesi sıfırsa). */
@WebServlet("/customers/delete")
public class CustomerDeleteServlet extends BaseServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id;
        try {
            id = parseId(req.getParameter("id"));
            String name = app().customers().getAccount(id).customer().fullName();
            app().customers().delete(id);
            flash(req, "success", name + " silindi.");
            redirect(req, resp, "/");
        } catch (NotFoundException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
        } catch (BusinessRuleException e) {
            flash(req, "error", e.getMessage());
            redirect(req, resp, "/customers/detail?id=" + req.getParameter("id").trim());
        }
    }
}
