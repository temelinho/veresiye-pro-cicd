package com.veresiyepro.web;

import com.veresiyepro.model.MailMessage;
import com.veresiyepro.model.Reminder;
import com.veresiyepro.service.BusinessRuleException;
import com.veresiyepro.service.MailException;
import com.veresiyepro.service.NotFoundException;
import com.veresiyepro.service.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/** FR-19: hatırlatma mailini gösterme, düzenleme ve gönderme. */
@WebServlet("/customers/reminder")
public class ReminderServlet extends BaseServlet {

    private static final Logger LOG = Logger.getLogger(ReminderServlet.class.getName());

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            long id = parseId(req.getParameter("id"));
            try {
                MailMessage draft = app().reminders().draft(id);
                show(req, resp, id, Map.of("subject", draft.subject(), "body", draft.body()));
            } catch (BusinessRuleException e) {
                refuse(req, resp, id, e);
            }
        } catch (NotFoundException e) {
            notFound(req, resp, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            long id = parseId(req.getParameter("id"));
            try {
                Reminder sent = app().reminders().send(id, req.getParameter("subject"), req.getParameter("body"));
                flash(req, "success", sent.simulated()
                        ? "Deneme modu: hatırlatma kaydedildi, gerçek mail gönderilmedi."
                        : "Hatırlatma gönderildi: " + sent.email());
                redirect(req, resp, "/customers/detail?id=" + id);
            } catch (ValidationException e) {
                req.setAttribute("errorField", e.getField());
                showWithError(req, resp, id, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
            } catch (MailException e) {
                LOG.log(Level.WARNING, "Hatırlatma maili gönderilemedi", e);
                showWithError(req, resp, id, HttpServletResponse.SC_BAD_GATEWAY,
                        "Mail gönderilemedi. Metniniz duruyor, biraz sonra yeniden deneyin.");
            } catch (BusinessRuleException e) {
                refuse(req, resp, id, e);
            }
        } catch (NotFoundException e) {
            notFound(req, resp, e);
        }
    }

    private void refuse(HttpServletRequest req, HttpServletResponse resp, long id, BusinessRuleException e)
            throws IOException {
        flash(req, "error", e.getMessage());
        redirect(req, resp, "/customers/detail?id=" + id);
    }

    private void showWithError(HttpServletRequest req, HttpServletResponse resp, long id, int status, String message)
            throws ServletException, IOException {
        resp.setStatus(status);
        req.setAttribute("error", message);
        show(req, resp, id, formValues(req, "subject", "body"));
    }

    private void show(HttpServletRequest req, HttpServletResponse resp, long id, Map<String, String> form)
            throws ServletException, IOException {
        req.setAttribute("account", app().customers().getAccount(id));
        req.setAttribute("simulated", app().reminders().isSimulated());
        req.setAttribute("form", form);
        render(req, resp, "reminder");
    }
}
