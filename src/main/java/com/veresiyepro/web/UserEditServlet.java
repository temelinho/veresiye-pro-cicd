package com.veresiyepro.web;

import com.veresiyepro.model.User;
import com.veresiyepro.service.BusinessRuleException;
import com.veresiyepro.service.NotFoundException;
import com.veresiyepro.service.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** FR-20: kullanıcının adını, rolünü, parolasını ve etkinliğini değiştirme. */
@WebServlet("/users/edit")
public class UserEditServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            User user = app().users().get(parseId(req.getParameter("id")));
            Map<String, String> form = new HashMap<>();
            form.put("fullName", user.fullName());
            form.put("role", user.role().code());
            form.put("active", user.active() ? "true" : null);
            show(req, resp, user, form);
        } catch (NotFoundException e) {
            notFound(req, resp, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            User user = app().users().get(parseId(req.getParameter("id")));
            try {
                app().users().update(currentUser(req), user.id(), req.getParameter("fullName"),
                        req.getParameter("role"), "true".equals(req.getParameter("active")),
                        req.getParameter("password"));
                flash(req, "success", user.username() + " kullanıcısı güncellendi.");
                redirect(req, resp, "/users");
            } catch (ValidationException e) {
                showWithError(req, resp, user, HttpServletResponse.SC_BAD_REQUEST, e.getMessage(), e.getField());
            } catch (BusinessRuleException e) {
                showWithError(req, resp, user, HttpServletResponse.SC_CONFLICT, e.getMessage(), e.getCode());
            }
        } catch (NotFoundException e) {
            notFound(req, resp, e);
        }
    }

    private void showWithError(HttpServletRequest req, HttpServletResponse resp, User user, int status, String message,
                               String field) throws ServletException, IOException {
        resp.setStatus(status);
        req.setAttribute("error", message);
        req.setAttribute("errorField", field);
        show(req, resp, user, formValues(req, "fullName", "role", "active"));
    }

    private void show(HttpServletRequest req, HttpServletResponse resp, User user, Map<String, String> form)
            throws ServletException, IOException {
        req.setAttribute("editedUser", user);
        req.setAttribute("roles", app().users().roles());
        req.setAttribute("form", form);
        render(req, resp, "user-edit");
    }
}
