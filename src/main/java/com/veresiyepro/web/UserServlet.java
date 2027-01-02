package com.veresiyepro.web;

import com.veresiyepro.model.User;
import com.veresiyepro.service.BusinessRuleException;
import com.veresiyepro.service.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** FR-20: kullanıcı listesi ve yeni kullanıcı ekleme. */
@WebServlet("/users")
public class UserServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        show(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            User user = app().users().create(req.getParameter("username"), req.getParameter("fullName"),
                    req.getParameter("password"), req.getParameter("role"));
            flash(req, "success", user.username() + " kullanıcısı eklendi.");
            redirect(req, resp, "/users");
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
        req.setAttribute("form", formValues(req, "username", "fullName", "role"));   // parola geri yazılmaz
        show(req, resp);
    }

    private void show(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("users", app().users().list());
        req.setAttribute("roles", app().users().roles());
        render(req, resp, "users");
    }
}
