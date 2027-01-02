package com.veresiyepro.web;

import com.veresiyepro.service.BusinessRuleException;
import com.veresiyepro.service.NotFoundException;
import com.veresiyepro.service.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** FR-23: açık ödeme sözleri; POST bir sözü tutuldu veya iptal olarak kapatır. */
@WebServlet("/promises")
public class PromiseListServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("promises", app().promises().listOpen());
        render(req, resp, "promises");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            app().promises().close(parseId(req.getParameter("id")), req.getParameter("status"));
            flash(req, "success", "Ödeme sözü kapatıldı.");
            redirect(req, resp, "/promises");
        } catch (NotFoundException e) {
            notFound(req, resp, e);
        } catch (ValidationException | BusinessRuleException e) {
            flash(req, "error", e.getMessage());
            redirect(req, resp, "/promises");
        }
    }
}
