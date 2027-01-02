package com.veresiyepro.web;

import com.veresiyepro.service.BusinessRuleException;
import com.veresiyepro.service.NotFoundException;
import com.veresiyepro.service.ValidationException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** FR-21: kategori ekleme ve silme; ikisi de ürünler sayfasındaki formlardan gelir. */
@WebServlet({"/categories", "/categories/delete"})
public class CategoryServlet extends BaseServlet {

    /** Yalnızca form gönderimi bekler; adres doğrudan açılırsa ürünlere dön. */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        redirect(req, resp, "/products");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            if (req.getServletPath().endsWith("/delete")) {
                String name = app().products().deleteCategory(parseId(req.getParameter("id"))).name();
                flash(req, "success", name + " kategorisi silindi.");
            } else {
                String name = app().products().addCategory(req.getParameter("name")).name();
                flash(req, "success", name + " kategorisi eklendi.");
            }
        } catch (NotFoundException e) {
            notFound(req, resp, e);
            return;
        } catch (ValidationException | BusinessRuleException e) {
            flash(req, "error", e.getMessage());
        }
        redirect(req, resp, "/products");
    }
}
