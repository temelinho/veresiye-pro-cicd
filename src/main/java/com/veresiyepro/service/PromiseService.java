package com.veresiyepro.service;

import com.veresiyepro.model.Customer;
import com.veresiyepro.model.PaymentPromise;
import com.veresiyepro.model.PromiseStatus;
import com.veresiyepro.repository.CustomerRepository;
import com.veresiyepro.repository.LedgerEntryRepository;
import com.veresiyepro.repository.PromiseRepository;
import com.veresiyepro.util.Money;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;

/** Ödeme sözü kuralları (FR-23). */
public class PromiseService {

    private final CustomerRepository customers;
    private final LedgerEntryRepository entries;
    private final PromiseRepository promises;
    private final Clock clock;

    public PromiseService(CustomerRepository customers, LedgerEntryRepository entries, PromiseRepository promises,
                          Clock clock) {
        this.customers = customers;
        this.entries = entries;
        this.promises = promises;
        this.clock = clock;
    }

    /** @param rawDate ödeme günü, "2027-01-15" biçiminde */
    public PaymentPromise promise(long customerId, String rawDate, String rawAmount) {
        Customer customer = requireCustomer(customerId);
        LocalDate dueDate = parseDate(rawDate);
        BigDecimal amount = Money.parseAmount(rawAmount, "amount");
        synchronized (entries) {
            BigDecimal balance = entries.balanceOf(customerId);
            if (balance.signum() <= 0) {
                throw new BusinessRuleException("NO_DEBT", "Müşterinin borcu yok, ödeme sözü alınamaz");
            }
            if (amount.compareTo(balance) > 0) {
                throw new BusinessRuleException("PROMISE_EXCEEDS_DEBT",
                        "Söz verilen tutar mevcut borçtan fazla olamaz. Mevcut borç: " + Money.format(balance));
            }
            if (openPromise(customerId).isPresent()) {
                throw new BusinessRuleException("OPEN_PROMISE_EXISTS",
                        "Müşterinin açık bir ödeme sözü var. Önce onu kapatın.");
            }
            PaymentPromise promise = new PaymentPromise(null, customerId, customer.fullName(), dueDate, amount,
                    PromiseStatus.OPEN, LocalDateTime.now(clock), false);
            return get(promises.save(promise));
        }
    }

    /** @param status "KEPT" (tutuldu) veya "CANCELLED" (iptal) */
    public PaymentPromise close(long id, String status) {
        PaymentPromise promise = get(id);
        PromiseStatus newStatus;
        if ("KEPT".equals(status)) {
            newStatus = PromiseStatus.KEPT;
        } else if ("CANCELLED".equals(status)) {
            newStatus = PromiseStatus.CANCELLED;
        } else {
            throw new ValidationException("status", "Sözün sonucunu seçin (KEPT veya CANCELLED)");
        }
        if (!promises.close(id, newStatus)) {
            throw new BusinessRuleException("PROMISE_CLOSED", "Bu ödeme sözü zaten kapatılmış");
        }
        return promise.withStatus(newStatus);
    }

    public PaymentPromise get(long id) {
        return promises.findById(id, today()).orElseThrow(
                () -> new NotFoundException("Ödeme sözü bulunamadı: " + id));
    }

    /** Günü en yakın olan önce; günü geçenler de dahildir. */
    public List<PaymentPromise> listOpen() {
        return promises.findOpen(today());
    }

    public List<PaymentPromise> history(long customerId) {
        requireCustomer(customerId);
        return promises.findByCustomerId(customerId, today());
    }

    public Optional<PaymentPromise> openPromise(long customerId) {
        return history(customerId).stream().filter(p -> p.status() == PromiseStatus.OPEN).findFirst();
    }

    private LocalDate parseDate(String raw) {
        LocalDate date;
        try {
            date = LocalDate.parse(raw == null ? "" : raw.trim());
        } catch (DateTimeParseException e) {
            throw new ValidationException("dueDate", "Geçerli bir ödeme günü seçin");
        }
        if (date.isBefore(today()) || date.isAfter(today().plusYears(1))) {
            throw new ValidationException("dueDate", "Ödeme günü bugünden önce veya bir yıldan sonra olamaz");
        }
        return date;
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private Customer requireCustomer(long id) {
        return customers.findById(id).orElseThrow(() -> NotFoundException.customer(id));
    }
}
