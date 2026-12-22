package com.veresiyepro.web;

import com.veresiyepro.model.EntryType;
import com.veresiyepro.model.LedgerEntry;
import com.veresiyepro.service.BusinessRuleException;
import com.veresiyepro.service.NotFoundException;
import com.veresiyepro.service.ValidationException;
import com.veresiyepro.util.Money;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Müşteri kartındaki "Yeni Hareket" formu: veresiye yazma / tahsilat alma. */
@WebServlet("/customers/entries")
public class LedgerEntryServlet extends BaseServlet {

    /** Hatalı formdan sonra adres çubuğu bu yolda kalır; yeniden açılırsa ana sayfaya dön. */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        redirect(req, resp, "/");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long customerId;
        try {
            customerId = parseId(req.getParameter("customerId"));
        } catch (NotFoundException e) {
            notFound(req, resp, e);
            return;
        }
        try {
            LedgerEntry entry = app().ledger().record(customerId, req.getParameter("type"),
                    req.getParameter("amount"), req.getParameter("description"));
            String what = entry.type() == EntryType.DEBT ? "Veresiye yazıldı" : "Tahsilat alındı";
            flash(req, "success", what + ": " + Money.format(entry.amount()));
            redirect(req, resp, "/customers/detail?id=" + customerId);
        } catch (NotFoundException e) {
            notFound(req, resp, e);
        } catch (ValidationException e) {
            showWithError(req, resp, customerId, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (BusinessRuleException e) {
            showWithError(req, resp, customerId, HttpServletResponse.SC_CONFLICT, e.getMessage());
        }
    }

    private void showWithError(HttpServletRequest req, HttpServletResponse resp, long customerId, int status,
                               String message) throws ServletException, IOException {
        resp.setStatus(status);
        req.setAttribute("error", message);
        req.setAttribute("form", formValues(req, "type", "amount", "description"));
        CustomerDetailServlet.populate(this, req, customerId);
        render(req, resp, "customer-detail");
    }
}
