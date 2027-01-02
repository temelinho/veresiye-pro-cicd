package com.veresiyepro.web;

import com.veresiyepro.model.Sale;
import com.veresiyepro.service.NotFoundException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** FR-22: satışın fişi. */
@WebServlet("/sales/detail")
public class SaleDetailServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            Sale sale = app().sales().get(parseId(req.getParameter("id")));
            req.setAttribute("sale", sale);
            req.setAttribute("account", app().customers().getAccount(sale.customerId()));
            render(req, resp, "sale-detail");
        } catch (NotFoundException e) {
            notFound(req, resp, e);
        }
    }
}
