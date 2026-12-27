package com.veresiyepro.web;

import com.veresiyepro.model.ShopProfile;
import com.veresiyepro.service.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** FR-17: dükkân bilgilerini görüntüleme ve değiştirme. */
@WebServlet("/shop")
public class ShopServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Map<String, String> form = new HashMap<>();
        app().shop().profile().ifPresent(profile -> fill(form, profile));
        req.setAttribute("form", form);
        render(req, resp, "shop");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            app().shop().update(req.getParameter("shopName"), req.getParameter("ownerName"),
                    req.getParameter("phone"), req.getParameter("email"));
            flash(req, "success", "Dükkân bilgileri kaydedildi.");
            redirect(req, resp, "/shop");
        } catch (ValidationException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            req.setAttribute("error", e.getMessage());
            req.setAttribute("errorField", e.getField());
            req.setAttribute("form", formValues(req, "shopName", "ownerName", "phone", "email"));
            render(req, resp, "shop");
        }
    }

    private static void fill(Map<String, String> form, ShopProfile profile) {
        form.put("shopName", profile.shopName());
        form.put("ownerName", profile.ownerName());
        form.put("phone", profile.phone());
        form.put("email", profile.email());
    }
}
