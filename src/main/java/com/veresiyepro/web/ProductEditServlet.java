package com.veresiyepro.web;

import com.veresiyepro.model.Product;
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

/** FR-21: ürünün adını, kategorisini, fiyatını değiştirme ve satışa kapatma. */
@WebServlet("/products/edit")
public class ProductEditServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            Product product = app().products().get(parseId(req.getParameter("id")));
            Map<String, String> form = new HashMap<>();
            form.put("name", product.name());
            form.put("categoryId", product.category().id().toString());
            form.put("price", Money.formatPlain(product.price()));
            form.put("active", product.active() ? "true" : null);
            show(req, resp, product, form);
        } catch (NotFoundException e) {
            notFound(req, resp, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            Product product = app().products().get(parseId(req.getParameter("id")));
            try {
                Product updated = app().products().update(product.id(), req.getParameter("name"),
                        req.getParameter("categoryId"), req.getParameter("price"),
                        "true".equals(req.getParameter("active")));
                flash(req, "success", updated.name() + " güncellendi.");
                redirect(req, resp, "/products");
            } catch (ValidationException e) {
                showWithError(req, resp, product, HttpServletResponse.SC_BAD_REQUEST, e.getMessage(), e.getField());
            } catch (BusinessRuleException e) {
                showWithError(req, resp, product, HttpServletResponse.SC_CONFLICT, e.getMessage(), e.getCode());
            }
        } catch (NotFoundException e) {
            notFound(req, resp, e);
        }
    }

    private void showWithError(HttpServletRequest req, HttpServletResponse resp, Product product, int status,
                               String message, String field) throws ServletException, IOException {
        resp.setStatus(status);
        req.setAttribute("error", message);
        req.setAttribute("errorField", field);
        show(req, resp, product, formValues(req, "name", "categoryId", "price", "active"));
    }

    private void show(HttpServletRequest req, HttpServletResponse resp, Product product, Map<String, String> form)
            throws ServletException, IOException {
        req.setAttribute("product", product);
        req.setAttribute("categories", app().products().categories());
        req.setAttribute("form", form);
        render(req, resp, "product-edit");
    }
}
