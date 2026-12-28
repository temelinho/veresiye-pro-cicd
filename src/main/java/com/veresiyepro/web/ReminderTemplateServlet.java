package com.veresiyepro.web;

import com.veresiyepro.model.ReminderTemplate;
import com.veresiyepro.service.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/** FR-19: dükkân sahibinin hatırlatma metnini belirlemesi. */
@WebServlet("/reminder-template")
public class ReminderTemplateServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        ReminderTemplate template = app().reminders().template();
        req.setAttribute("form", Map.of("subject", template.subject(), "body", template.body()));
        render(req, resp, "reminder-template");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            app().reminders().updateTemplate(req.getParameter("subject"), req.getParameter("body"));
            flash(req, "success", "Hatırlatma metni kaydedildi.");
            redirect(req, resp, "/reminder-template");
        } catch (ValidationException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            req.setAttribute("error", e.getMessage());
            req.setAttribute("errorField", e.getField());
            req.setAttribute("form", formValues(req, "subject", "body"));
            render(req, resp, "reminder-template");
        }
    }
}
