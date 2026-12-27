package com.veresiyepro.service;

import com.veresiyepro.model.Customer;
import com.veresiyepro.model.CustomerAccount;
import com.veresiyepro.repository.CustomerRepository;
import com.veresiyepro.repository.LedgerEntryRepository;
import com.veresiyepro.util.Emails;
import com.veresiyepro.util.Money;
import com.veresiyepro.util.Names;
import com.veresiyepro.util.PhoneNumbers;

import java.math.BigDecimal;
import java.text.Collator;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Müşteri kaydı, düzenleme, listeleme/arama ve silme kuralları (FR-01, FR-02, FR-03, FR-08, FR-13, FR-18). */
public class CustomerService {

    static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private final CustomerRepository customers;
    private final LedgerEntryRepository entries;
    private final Clock clock;

    public CustomerService(CustomerRepository customers, LedgerEntryRepository entries, Clock clock) {
        this.customers = customers;
        this.entries = entries;
        this.clock = clock;
    }

    /** FR-01, FR-02, FR-18: yeni müşteri kaydı. */
    public CustomerAccount register(String fullName, String phone, String email, String creditLimit) {
        String name = Names.normalize(fullName);
        String normalizedPhone = PhoneNumbers.normalize(phone);
        String normalizedEmail = Emails.normalize(email);
        BigDecimal limit = Money.parseOptional(creditLimit, "creditLimit");
        synchronized (entries) {
            requirePhoneAvailable(normalizedPhone, null);
            Customer saved = customers.save(
                    new Customer(null, name, normalizedPhone, normalizedEmail, limit, LocalDateTime.now(clock)));
            return new CustomerAccount(saved, ZERO);
        }
    }

    /**
     * FR-13, FR-18: ad, telefon, e-posta ve limiti değiştirir.
     *
     * <p>Limit mevcut borcun altına inebilir; bu durumda borç limitin altına düşene kadar
     * {@link LedgerService#recordDebt} yeni veresiyeyi reddeder.
     */
    public CustomerAccount update(long id, String fullName, String phone, String email, String creditLimit) {
        synchronized (entries) {
            Customer current = customers.findById(id).orElseThrow(() -> NotFoundException.customer(id));
            String name = Names.normalize(fullName);
            String normalizedPhone = PhoneNumbers.normalize(phone);
            String normalizedEmail = Emails.normalize(email);
            BigDecimal limit = Money.parseOptional(creditLimit, "creditLimit");
            requirePhoneAvailable(normalizedPhone, id);

            Customer updated = new Customer(id, name, normalizedPhone, normalizedEmail, limit, current.createdAt());
            customers.update(updated);
            return new CustomerAccount(updated, entries.balanceOf(id));
        }
    }

    /** FR-02: numara başka bir müşteride kayıtlıysa reddeder; müşterinin kendi numarası serbesttir. */
    private void requirePhoneAvailable(String phone, Long ownId) {
        if (phone == null) {
            return;
        }
        customers.findByPhone(phone).filter(other -> !other.id().equals(ownId)).ifPresent(other -> {
            throw new BusinessRuleException("DUPLICATE_PHONE",
                    "Bu telefon numarasıyla kayıtlı bir müşteri zaten var: " + phone);
        });
    }

    /**
     * FR-03: müşterileri güncel bakiyeleriyle listeler. Önce borcu en yüksek olanlar, sonra ada göre.
     *
     * @param query ad içinde (Türkçe harf duyarsız) ya da telefon içinde aranacak metin; boşsa hepsi
     */
    public List<CustomerAccount> listAccounts(String query) {
        Map<Long, BigDecimal> balances = entries.allBalances();
        String digits = query == null ? "" : query.replaceAll("\\D", "");
        Collator collator = Collator.getInstance(Names.TR);
        return customers.findAll().stream()
                .filter(c -> Names.containsIgnoreCase(c.fullName(), query)
                        || (digits.length() >= 3 && c.phone() != null && c.phone().contains(digits)))
                .map(c -> new CustomerAccount(c, balances.getOrDefault(c.id(), ZERO)))
                .sorted(Comparator.comparing(CustomerAccount::balance).reversed()
                        .thenComparing(a -> a.customer().fullName(), collator))
                .toList();
    }

    public CustomerAccount getAccount(long id) {
        Customer customer = customers.findById(id).orElseThrow(() -> NotFoundException.customer(id));
        return new CustomerAccount(customer, entries.balanceOf(id));
    }

    /** FR-08: bakiyesi sıfır olmayan müşteri silinemez. */
    public void delete(long id) {
        synchronized (entries) {
            CustomerAccount account = getAccount(id);
            if (account.balance().signum() != 0) {
                throw new BusinessRuleException("BALANCE_NOT_ZERO",
                        "Bakiyesi sıfır olmayan müşteri silinemez. Güncel bakiye: " + Money.format(account.balance()));
            }
            entries.deleteByCustomerId(id);
            customers.deleteById(id);
        }
    }
}
