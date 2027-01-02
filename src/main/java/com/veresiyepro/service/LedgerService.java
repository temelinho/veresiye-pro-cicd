package com.veresiyepro.service;

import com.veresiyepro.model.Customer;
import com.veresiyepro.model.EntryType;
import com.veresiyepro.model.LedgerEntry;
import com.veresiyepro.model.LedgerSummary;
import com.veresiyepro.repository.CustomerRepository;
import com.veresiyepro.repository.LedgerEntryRepository;
import com.veresiyepro.util.Money;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Veresiye (borç) ve tahsilat hareketleri ile bakiye kuralları (FR-04 ... FR-07, FR-09, FR-10, FR-14). */
public class LedgerService {

    public static final int MAX_DESCRIPTION = 200;

    private final CustomerRepository customers;
    private final LedgerEntryRepository entries;
    private final Clock clock;

    public LedgerService(CustomerRepository customers, LedgerEntryRepository entries, Clock clock) {
        this.customers = customers;
        this.entries = entries;
        this.clock = clock;
    }

    /** Form/API'den gelen metin türünü ("DEBT" / "PAYMENT") çözer ve ilgili hareketi kaydeder. */
    public LedgerEntry record(long customerId, String type, String amount, String description) {
        return switch (parseType(type)) {
            case DEBT -> recordDebt(customerId, amount, description);
            case PAYMENT -> recordPayment(customerId, amount, description);
        };
    }

    /** FR-04, FR-07: veresiye yaz; limit tanımlıysa aşılamaz. */
    public LedgerEntry recordDebt(long customerId, String amountText, String description) {
        Customer customer = requireCustomer(customerId);
        BigDecimal amount = Money.parseAmount(amountText, "amount");
        String desc = normalizeDescription(description);
        synchronized (entries) {
            BigDecimal balance = entries.balanceOf(customerId);
            requireWithinLimit(customer, balance, amount);
            return entries.save(new LedgerEntry(null, customerId, EntryType.DEBT, amount, desc, LocalDateTime.now(clock)));
        }
    }

    /** FR-07: yeni borç, limit tanımlıysa onu aşamaz. */
    static void requireWithinLimit(Customer customer, BigDecimal balance, BigDecimal amount) {
        if (customer.hasCreditLimit() && balance.add(amount).compareTo(customer.creditLimit()) > 0) {
            throw new BusinessRuleException("CREDIT_LIMIT_EXCEEDED",
                    "Veresiye limiti aşılıyor. Limit: " + Money.format(customer.creditLimit())
                            + ", mevcut borç: " + Money.format(balance)
                            + ", kalan: " + Money.format(customer.creditLimit().subtract(balance)));
        }
    }

    /** FR-05: tahsilat al; mevcut borçtan fazla tahsilat yapılamaz. */
    public LedgerEntry recordPayment(long customerId, String amountText, String description) {
        requireCustomer(customerId);
        BigDecimal amount = Money.parseAmount(amountText, "amount");
        String desc = normalizeDescription(description);
        synchronized (entries) {
            BigDecimal balance = entries.balanceOf(customerId);
            if (balance.signum() <= 0) {
                throw new BusinessRuleException("NO_DEBT", "Müşterinin borcu yok, tahsilat yapılamaz");
            }
            if (amount.compareTo(balance) > 0) {
                throw new BusinessRuleException("PAYMENT_EXCEEDS_DEBT",
                        "Tahsilat tutarı mevcut borçtan fazla olamaz. Mevcut borç: " + Money.format(balance));
            }
            return entries.save(new LedgerEntry(null, customerId, EntryType.PAYMENT, amount, desc, LocalDateTime.now(clock)));
        }
    }

    /**
     * FR-14: hatalı hareketi iptal eder. Kayıt silinmez, yalnızca bakiyeye katılmaz.
     *
     * <p>Veresiye iptali bakiyeyi eksiye düşürecekse reddedilir. Tahsilat iptali, borç limiti aşsa bile
     * yapılabilir; çünkü limit yeni veresiyeyi sınırlar, var olan borcu değil.
     */
    public LedgerEntry cancel(long customerId, long entryId) {
        requireCustomer(customerId);
        synchronized (entries) {
            LedgerEntry entry = entries.findById(entryId)
                    .filter(e -> e.customerId() == customerId)
                    .orElseThrow(() -> new NotFoundException("Hareket bulunamadı: " + entryId));
            if (entry.isCancelled()) {
                throw new BusinessRuleException("ALREADY_CANCELLED", "Bu hareket zaten iptal edilmiş");
            }
            if (entry.type() == EntryType.DEBT
                    && entry.amount().compareTo(entries.balanceOf(customerId)) > 0) {
                throw new BusinessRuleException("CANCEL_EXCEEDS_BALANCE",
                        "Bu veresiyenin tahsilatı alınmış. Önce ilgili tahsilatı iptal edin.");
            }
            LocalDateTime now = LocalDateTime.now(clock);
            entries.cancel(entryId, now);
            return entry.cancelledAt(now);
        }
    }

    /** FR-09: hareket geçmişi, yeniden eskiye. */
    public List<LedgerEntry> history(long customerId) {
        requireCustomer(customerId);
        return entries.findByCustomerId(customerId);
    }

    public BigDecimal balanceOf(long customerId) {
        requireCustomer(customerId);
        return entries.balanceOf(customerId);
    }

    /** FR-10: toplam alacak, borçlu müşteri sayısı, toplam müşteri sayısı. */
    public LedgerSummary summary() {
        Map<Long, BigDecimal> balances = entries.allBalances();
        BigDecimal total = balances.values().stream()
                .filter(b -> b.signum() > 0)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        int debtors = (int) balances.values().stream().filter(b -> b.signum() > 0).count();
        return new LedgerSummary(total, debtors, customers.findAll().size());
    }

    static EntryType parseType(String type) {
        if (type == null || type.isBlank()) {
            throw new ValidationException("type", "Hareket türü seçilmeli (DEBT veya PAYMENT)");
        }
        try {
            return EntryType.valueOf(type.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("type", "Geçersiz hareket türü: " + type + " (DEBT veya PAYMENT olmalı)");
        }
    }

    private Customer requireCustomer(long customerId) {
        return customers.findById(customerId).orElseThrow(() -> NotFoundException.customer(customerId));
    }

    private static String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        String d = description.trim().replaceAll("\\s+", " ");
        if (d.codePoints().anyMatch(Character::isISOControl)) {
            throw new ValidationException("description", "Açıklama geçersiz karakter içeriyor");
        }
        if (d.length() > MAX_DESCRIPTION) {
            throw new ValidationException("description", "Açıklama en fazla " + MAX_DESCRIPTION + " karakter olabilir");
        }
        return d;
    }
}
