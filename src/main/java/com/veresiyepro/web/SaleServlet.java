package com.veresiyepro.web;

import com.veresiyepro.model.Product;
import com.veresiyepro.service.BusinessRuleException;
import com.veresiyepro.service.NotFoundException;
import com.veresiyepro.service.SaleService;
import com.veresiyepro.service.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** FR-22: müşteriye ürün seçerek veresiye satış. Her ürünün adedi "quantity_ürünNo" alanında gelir. */
@WebServlet("/sales/new")
public class SaleServlet extends BaseServlet {

    private static final String QUANTITY_PREFIX = "quantity_";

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
                app().sales().sell(currentUser(req), customerId, lines(req));
                flash(req, "success", "Satış kaydedildi, tutar borca yazıldı.");
                redirect(req, resp, "/customers/detail?id=" + customerId);
            } catch (ValidationException e) {
                showWithError(req, resp, customerId, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
            } catch (BusinessRuleException e) {
                showWithError(req, resp, customerId, HttpServletResponse.SC_CONFLICT, e.getMessage());
            }
        } catch (NotFoundException e) {
            notFound(req, resp, e);
        }
    }

    /** Adedi boş veya 0 bırakılan ürünler satışa katılmaz. */
    private static List<SaleService.Line> lines(HttpServletRequest req) {
        List<SaleService.Line> lines = new ArrayList<>();
        req.getParameterMap().forEach((name, values) -> {
            String quantity = values[0].trim();
            if (name.startsWith(QUANTITY_PREFIX) && !quantity.isEmpty() && !quantity.equals("0")) {
                lines.add(new SaleService.Line(name.substring(QUANTITY_PREFIX.length()), quantity));
            }
        });
        return lines;
    }

    private void showWithError(HttpServletRequest req, HttpServletResponse resp, long customerId, int status,
                               String message) throws ServletException, IOException {
        resp.setStatus(status);
        req.setAttribute("error", message);
        show(req, resp, customerId);
    }

    private void show(HttpServletRequest req, HttpServletResponse resp, long customerId)
            throws ServletException, IOException {
        List<Product> products = app().products().list(null).stream().filter(Product::active).toList();
        Map<Long, String> quantities = new HashMap<>();
        products.forEach(p -> quantities.put(p.id(), req.getParameter(QUANTITY_PREFIX + p.id())));
        req.setAttribute("account", app().customers().getAccount(customerId));
        req.setAttribute("products", products);
        req.setAttribute("quantities", quantities);
        render(req, resp, "sale-new");
    }
}
