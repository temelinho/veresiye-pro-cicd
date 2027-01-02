package com.veresiyepro.service;

import com.veresiyepro.model.Customer;
import com.veresiyepro.model.EntryType;
import com.veresiyepro.model.LedgerEntry;
import com.veresiyepro.model.MovementType;
import com.veresiyepro.model.Product;
import com.veresiyepro.model.Sale;
import com.veresiyepro.model.SaleItem;
import com.veresiyepro.model.StockMovement;
import com.veresiyepro.model.User;
import com.veresiyepro.repository.CustomerRepository;
import com.veresiyepro.repository.LedgerEntryRepository;
import com.veresiyepro.repository.ProductRepository;
import com.veresiyepro.repository.SaleRepository;
import com.veresiyepro.repository.StockRepository;
import com.veresiyepro.util.Money;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Ürün seçerek veresiye satış ve stok kuralları (FR-22). Satışın iptali {@link LedgerService#cancel} ile yapılır. */
public class SaleService {

    public static final int MAX_QUANTITY = 10_000;
    private static final Pattern QUANTITY = Pattern.compile("\\d{1,5}");

    /** Formdan veya API'den geldiği gibi, henüz denetlenmemiş satır. */
    public record Line(String productId, String quantity) {
    }

    private final CustomerRepository customers;
    private final LedgerEntryRepository entries;
    private final ProductRepository products;
    private final SaleRepository sales;
    private final StockRepository stock;
    private final Clock clock;

    public SaleService(CustomerRepository customers, LedgerEntryRepository entries, ProductRepository products,
                       SaleRepository sales, StockRepository stock, Clock clock) {
        this.customers = customers;
        this.entries = entries;
        this.products = products;
        this.sales = sales;
        this.stock = stock;
        this.clock = clock;
    }

    /** Satış tutarını müşterinin borcuna yazar ve stoktan düşer; veresiye limiti burada da geçerlidir. */
    public Sale sell(User seller, long customerId, List<Line> lines) {
        Customer customer = requireCustomer(customerId);
        // Stok ve bakiye kontrolü ile kayıt arasına başka satış, tahsilat veya iptal girmesin
        synchronized (entries) {
            List<SaleItem> items = toItems(lines);
            Sale sale = new Sale(null, customerId, null, seller.username(), LocalDateTime.now(clock), false, items);
            BigDecimal total = sale.total();
            if (total.compareTo(Money.MAX_AMOUNT) > 0) {
                throw new ValidationException("items",
                        "Satış tutarı en fazla " + Money.format(Money.MAX_AMOUNT) + " olabilir");
            }
            LedgerService.requireWithinLimit(customer, entries.balanceOf(customerId), total);
            return sales.save(sale, new LedgerEntry(null, customerId, EntryType.DEBT, total, describe(items),
                    sale.createdAt()));
        }
    }

    public Sale get(long id) {
        return sales.findById(id).orElseThrow(() -> new NotFoundException("Satış bulunamadı: " + id));
    }

    /** Yeniden eskiye sıralı; iptal edilenler de dahildir. */
    public List<Sale> history(long customerId) {
        requireCustomer(customerId);
        return sales.findByCustomerId(customerId);
    }

    /**
     * Elle stok girişi veya çıkışı.
     *
     * @param type "IN" (giriş) veya "OUT" (fire, düzeltme); satış hareketleri buradan girilemez
     */
    public Product moveStock(long productId, String type, String rawQuantity) {
        requireProduct(productId);
        boolean in = "IN".equals(type);
        if (!in && !"OUT".equals(type)) {
            throw new ValidationException("type", "Stok hareketi türü seçin (IN veya OUT)");
        }
        int quantity = parseQuantity(rawQuantity);
        synchronized (entries) {
            if (!in) {
                requireStock(requireProduct(productId), quantity);
            }
            stock.save(new StockMovement(null, productId, in ? MovementType.IN : MovementType.OUT,
                    in ? quantity : -quantity, LocalDateTime.now(clock)));
            return requireProduct(productId);
        }
    }

    public List<StockMovement> movements(long productId) {
        requireProduct(productId);
        return stock.findByProductId(productId);
    }

    private List<SaleItem> toItems(List<Line> lines) {
        if (lines.isEmpty()) {
            throw new ValidationException("items", "En az bir ürün seçin");
        }
        List<SaleItem> items = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (Line line : lines) {
            Product product = findProduct(line.productId());
            int quantity = parseQuantity(line.quantity());
            if (!seen.add(product.id())) {
                throw new ValidationException("items", "Aynı ürün iki kez yazılmış: " + product.name());
            }
            if (!product.active()) {
                throw new BusinessRuleException("PRODUCT_INACTIVE", "Ürün satışa kapalı: " + product.name());
            }
            requireStock(product, quantity);
            items.add(new SaleItem(product.id(), product.name(), quantity, product.price()));
        }
        return items;
    }

    private Product findProduct(String rawId) {
        try {
            return products.findById(Long.parseLong(rawId == null ? "" : rawId.trim())).orElseThrow(
                    () -> new ValidationException("items", "Ürün bulunamadı: " + rawId));
        } catch (NumberFormatException e) {
            throw new ValidationException("items", "Ürün bulunamadı: " + rawId);
        }
    }

    private static void requireStock(Product product, int quantity) {
        if (quantity > product.stock()) {
            throw new BusinessRuleException("INSUFFICIENT_STOCK",
                    "Stok yetersiz: " + product.name() + ". Stoktaki adet: " + product.stock());
        }
    }

    private static int parseQuantity(String raw) {
        String text = raw == null ? "" : raw.trim();
        int quantity = QUANTITY.matcher(text).matches() ? Integer.parseInt(text) : 0;
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            throw new ValidationException("quantity", "Adet 1 ile " + MAX_QUANTITY + " arasında tam sayı olmalı");
        }
        return quantity;
    }

    /** Hesap hareketinde görünen açıklama: "Satış: 2 Ekmek, 1 Süt". */
    private static String describe(List<SaleItem> items) {
        String text = items.stream().map(i -> i.quantity() + " " + i.productName())
                .collect(Collectors.joining(", ", "Satış: ", ""));
        int max = LedgerService.MAX_DESCRIPTION;
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    private Customer requireCustomer(long id) {
        return customers.findById(id).orElseThrow(() -> NotFoundException.customer(id));
    }

    private Product requireProduct(long id) {
        return products.findById(id).orElseThrow(() -> new NotFoundException("Ürün bulunamadı: " + id));
    }
}
