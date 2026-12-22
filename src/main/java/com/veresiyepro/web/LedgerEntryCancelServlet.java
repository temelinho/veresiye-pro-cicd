package com.veresiyepro.web;

import com.veresiyepro.model.LedgerEntry;
import com.veresiyepro.service.BusinessRuleException;
import com.veresiyepro.service.NotFoundException;
import com.veresiyepro.util.Money;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** FR-14: hatalı yazılan veresiye veya tahsilatı iptal etme. */
@WebServlet("/customers/entries/cancel")
public class LedgerEntryCancelServlet extends BaseServlet {

    /** İptal yalnızca POST ile yapılır; adres doğrudan açılırsa ana sayfaya dön. */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        redirect(req, resp, "/");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            long customerId = parseId(req.getParameter("customerId"));
            long entryId = parseId(req.getParameter("entryId"));
            try {
                LedgerEntry entry = app().ledger().cancel(customerId, entryId);
                flash(req, "success", entry.type().getLabel() + " iptal edildi: " + Money.format(entry.amount()));
            } catch (BusinessRuleException e) {
                flash(req, "error", e.getMessage());
            }
            redirect(req, resp, "/customers/detail?id=" + customerId);
        } catch (NotFoundException e) {
            notFound(req, resp, e);
        }
    }
}
