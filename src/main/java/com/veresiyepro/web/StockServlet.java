package com.veresiyepro.web;

import com.veresiyepro.model.Product;
import com.veresiyepro.service.BusinessRuleException;
import com.veresiyepro.service.NotFoundException;
import com.veresiyepro.service.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** FR-22: ürünün stok hareketleri, elle stok girişi ve çıkışı. */
@WebServlet("/products/stock")
public class StockServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            show(req, resp, parseId(req.getParameter("id")));
        } catch (NotFoundException e) {
            notFound(req, resp, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            long id = parseId(req.getParameter("id"));
            try {
                Product product = app().sales().moveStock(id, req.getParameter("type"), req.getParameter("quantity"));
                flash(req, "success", "Stok güncellendi: " + product.stock() + " adet.");
                redirect(req, resp, "/products/stock?id=" + id);
            } catch (ValidationException e) {
                showWithError(req, resp, id, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
            } catch (BusinessRuleException e) {
                showWithError(req, resp, id, HttpServletResponse.SC_CONFLICT, e.getMessage());
            }
        } catch (NotFoundException e) {
            notFound(req, resp, e);
        }
    }

    private void showWithError(HttpServletRequest req, HttpServletResponse resp, long id, int status, String message)
            throws ServletException, IOException {
        resp.setStatus(status);
        req.setAttribute("error", message);
        req.setAttribute("form", formValues(req, "type", "quantity"));
        show(req, resp, id);
    }

    private void show(HttpServletRequest req, HttpServletResponse resp, long id) throws ServletException, IOException {
        req.setAttribute("product", app().products().get(id));
        req.setAttribute("movements", app().sales().movements(id));
        render(req, resp, "stock");
    }
}
