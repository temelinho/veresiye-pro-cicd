package com.veresiyepro.service;

import com.veresiyepro.model.Customer;
import com.veresiyepro.model.MailMessage;
import com.veresiyepro.model.Reminder;
import com.veresiyepro.model.ReminderTemplate;
import com.veresiyepro.model.ShopProfile;
import com.veresiyepro.repository.CustomerRepository;
import com.veresiyepro.repository.LedgerEntryRepository;
import com.veresiyepro.repository.ReminderRepository;
import com.veresiyepro.repository.ShopProfileRepository;
import com.veresiyepro.util.Money;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Borç hatırlatma maili kuralları (FR-19). Mail yalnızca dükkân sahibinin isteğiyle gönderilir. */
public class ReminderService {

    public static final int MAX_SUBJECT = 150;
    public static final int MAX_BODY = 2000;

    static final ReminderTemplate DEFAULT_TEMPLATE = new ReminderTemplate(
            "{dükkan} hesabınız hakkında",
            """
            Sayın {müşteri},

            Dükkânımızdaki güncel borcunuz {borç}.

            Uygun olduğunuzda ödemenizi bekleriz. Ödeme yaptıysanız bu mesajı dikkate almayın.

            İyi günler dileriz,
            {sahip}
            {dükkan}""");

    private static final List<String> FIELDS = List.of("{müşteri}", "{borç}", "{dükkan}", "{sahip}");
    private static final Pattern FIELD = Pattern.compile("\\{[^{}\\n]*}");

    private final CustomerRepository customers;
    private final LedgerEntryRepository entries;
    private final ShopProfileRepository profiles;
    private final ReminderRepository reminders;
    private final MailSender mailSender;
    private final Clock clock;

    public ReminderService(CustomerRepository customers, LedgerEntryRepository entries, ShopProfileRepository profiles,
                           ReminderRepository reminders, MailSender mailSender, Clock clock) {
        this.customers = customers;
        this.entries = entries;
        this.profiles = profiles;
        this.reminders = reminders;
        this.mailSender = mailSender;
        this.clock = clock;
    }

    /** Dükkân sahibi şablon kaydetmemişse hazır metin döner. */
    public ReminderTemplate template() {
        return reminders.findTemplate().orElse(DEFAULT_TEMPLATE);
    }

    public ReminderTemplate updateTemplate(String subject, String body) {
        ReminderTemplate template = new ReminderTemplate(normalizeSubject(subject), normalizeBody(body));
        requireKnownFields(template.subject(), "subject");
        requireKnownFields(template.body(), "body");
        reminders.saveTemplate(template);
        return template;
    }

    /** Göndermeden önce gösterilecek, alanları doldurulmuş mail. Hiçbir şey göndermez. */
    public MailMessage draft(long customerId) {
        Customer customer = requireCustomer(customerId);
        BigDecimal balance = requireSendable(customer);
        ShopProfile shop = requireShop();
        ReminderTemplate template = template();
        Map<String, String> values = Map.of(
                "{müşteri}", customer.fullName(),
                "{borç}", Money.format(balance),
                "{dükkan}", shop.shopName(),
                "{sahip}", shop.ownerName());
        return message(customer, shop, fill(template.subject(), values), fill(template.body(), values));
    }

    /**
     * Dükkân sahibinin onayladığı metni gönderir.
     *
     * @throws MailException gönderilemezse; bu durumda kayıt oluşmaz ve aynı gün yeniden denenebilir
     */
    public Reminder send(long customerId, String subject, String body) {
        Customer customer = requireCustomer(customerId);
        String finalSubject = normalizeSubject(subject);
        String finalBody = normalizeBody(body);
        requireNoFields(finalSubject, "subject");
        requireNoFields(finalBody, "body");
        // Düğmeye iki kez basılırsa ikinci istek, birincinin kaydını görüp reddedilir
        synchronized (reminders) {
            requireSendable(customer);
            mailSender.send(message(customer, requireShop(), finalSubject, finalBody));
            return reminders.save(new Reminder(null, customerId, customer.email(), finalSubject, finalBody,
                    LocalDateTime.now(clock), mailSender.isSimulated()));
        }
    }

    /** Müşteriye gönderilmiş hatırlatmalar, yeniden eskiye. */
    public List<Reminder> history(long customerId) {
        requireCustomer(customerId);
        return reminders.findByCustomerId(customerId);
    }

    public boolean isSimulated() {
        return mailSender.isSimulated();
    }

    /** @return müşterinin güncel borcu */
    private BigDecimal requireSendable(Customer customer) {
        BigDecimal balance = entries.balanceOf(customer.id());
        if (balance.signum() <= 0) {
            throw new BusinessRuleException("NO_DEBT", "Müşterinin borcu yok, hatırlatma gönderilemez");
        }
        if (customer.email() == null) {
            throw new BusinessRuleException("NO_EMAIL",
                    "Müşterinin e-posta adresi yok. Önce \"Düzenle\" ekranından ekleyin.");
        }
        boolean sentToday = reminders.findByCustomerId(customer.id()).stream()
                .anyMatch(r -> r.sentAt().toLocalDate().equals(LocalDateTime.now(clock).toLocalDate()));
        if (sentToday) {
            throw new BusinessRuleException("ALREADY_SENT_TODAY",
                    "Bu müşteriye bugün hatırlatma gönderildi. Yarın yeniden gönderebilirsiniz.");
        }
        return balance;
    }

    /** Müşteri mailin kimden geldiğini bilmeli. */
    private ShopProfile requireShop() {
        return profiles.find().orElseThrow(() -> new BusinessRuleException("NO_SHOP_PROFILE",
                "Hatırlatma göndermek için önce dükkân bilgilerini kaydedin"));
    }

    private Customer requireCustomer(long customerId) {
        return customers.findById(customerId).orElseThrow(() -> NotFoundException.customer(customerId));
    }

    private static MailMessage message(Customer customer, ShopProfile shop, String subject, String body) {
        return new MailMessage(customer.email(), shop.shopName(), shop.email(), subject, body);
    }

    /** Tek geçişte doldurur; müşteri adında "{borç}" yazsa bile yeniden işlenmez. */
    private static String fill(String text, Map<String, String> values) {
        return FIELD.matcher(text).replaceAll(m ->
                Matcher.quoteReplacement(values.getOrDefault(m.group(), m.group())));
    }

    private static void requireKnownFields(String text, String field) {
        FIELD.matcher(text).results().map(MatchResult::group).filter(f -> !FIELDS.contains(f)).findFirst()
                .ifPresent(unknown -> {
                    throw new ValidationException(field, "Bilinmeyen alan: " + unknown
                            + ". Kullanılabilecekler: " + String.join(", ", FIELDS));
                });
    }

    /** Müşteriye "{borç}" gibi doldurulmamış bir metin gitmesin. */
    private static void requireNoFields(String text, String field) {
        FIELDS.stream().filter(text::contains).findFirst().ifPresent(left -> {
            throw new ValidationException(field, "Metinde doldurulmamış alan var: " + left);
        });
    }

    private static String normalizeSubject(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("subject", "Konu boş olamaz");
        }
        String subject = raw.strip();
        if (subject.length() > MAX_SUBJECT) {
            throw new ValidationException("subject", "Konu en fazla " + MAX_SUBJECT + " karakter olabilir");
        }
        // Satır sonu da yasak: mail başlığına gizlice alıcı eklenmesini önler
        if (subject.codePoints().anyMatch(Character::isISOControl)) {
            throw new ValidationException("subject", "Konu tek satır olmalı ve özel karakter içermemeli");
        }
        return subject;
    }

    private static String normalizeBody(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("body", "Mail metni boş olamaz");
        }
        String body = raw.replaceAll("\\r\\n?", "\n").strip();
        if (body.length() > MAX_BODY) {
            throw new ValidationException("body", "Mail metni en fazla " + MAX_BODY + " karakter olabilir");
        }
        if (body.codePoints().anyMatch(c -> Character.isISOControl(c) && c != '\n' && c != '\t')) {
            throw new ValidationException("body", "Mail metni geçersiz karakter içeriyor");
        }
        return body;
    }
}
