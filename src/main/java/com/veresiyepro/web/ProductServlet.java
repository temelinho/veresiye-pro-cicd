package com.veresiyepro.web;

import com.veresiyepro.model.Product;
import com.veresiyepro.service.BusinessRuleException;
import com.veresiyepro.service.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** FR-21: ürün listesi, arama ve yeni ürün ekleme. */
@WebServlet("/products")
public class ProductServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        show(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            Product product = app().products().create(req.getParameter("name"), req.getParameter("categoryId"),
                    req.getParameter("price"));
            flash(req, "success", product.name() + " eklendi.");
            redirect(req, resp, "/products");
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
        req.setAttribute("form", formValues(req, "name", "categoryId", "price"));
        show(req, resp);
    }

    private void show(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String query = req.getParameter("q");
        req.setAttribute("q", query);
        req.setAttribute("products", app().products().list(query));
        req.setAttribute("categories", app().products().categories());
        render(req, resp, "products");
    }
}
