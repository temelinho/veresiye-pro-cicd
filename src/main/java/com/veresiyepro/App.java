package com.veresiyepro;

import com.veresiyepro.repository.CustomerRepository;
import com.veresiyepro.repository.LedgerEntryRepository;
import com.veresiyepro.repository.ProductRepository;
import com.veresiyepro.repository.ShopProfileRepository;
import com.veresiyepro.repository.UserRepository;
import com.veresiyepro.repository.jdbc.JdbcAuditRepository;
import com.veresiyepro.repository.jdbc.JdbcCategoryRepository;
import com.veresiyepro.repository.jdbc.JdbcCustomerRepository;
import com.veresiyepro.repository.jdbc.JdbcLedgerEntryRepository;
import com.veresiyepro.repository.jdbc.JdbcProductRepository;
import com.veresiyepro.repository.jdbc.JdbcPromiseRepository;
import com.veresiyepro.repository.jdbc.JdbcReminderRepository;
import com.veresiyepro.repository.jdbc.JdbcSaleRepository;
import com.veresiyepro.repository.jdbc.JdbcShopProfileRepository;
import com.veresiyepro.repository.jdbc.JdbcStockRepository;
import com.veresiyepro.repository.jdbc.JdbcUserRepository;
import com.veresiyepro.service.AuditService;
import com.veresiyepro.service.CustomerService;
import com.veresiyepro.service.LedgerService;
import com.veresiyepro.service.MailSender;
import com.veresiyepro.service.ProductService;
import com.veresiyepro.service.PromiseService;
import com.veresiyepro.service.ReminderService;
import com.veresiyepro.service.SaleService;
import com.veresiyepro.service.ShopService;
import com.veresiyepro.service.UserService;

import javax.sql.DataSource;
import java.time.Clock;

/** Uygulamanın bileşenlerini birbirine bağlayan basit "composition root". */
public record App(DataSource dataSource, CustomerService customers, LedgerService ledger, ShopService shop,
                  ReminderService reminders, UserService users, ProductService products, SaleService sales,
                  PromiseService promises, AuditService audit, String version) {

    public static App create(DataSource dataSource, Clock clock, MailSender mailSender, String version) {
        CustomerRepository customerRepo = new JdbcCustomerRepository(dataSource);
        LedgerEntryRepository entryRepo = new JdbcLedgerEntryRepository(dataSource);
        ShopProfileRepository shopRepo = new JdbcShopProfileRepository(dataSource);
        ProductRepository productRepo = new JdbcProductRepository(dataSource);
        UserRepository userRepo = new JdbcUserRepository(dataSource);
        return new App(dataSource,
                new CustomerService(customerRepo, entryRepo, clock),
                new LedgerService(customerRepo, entryRepo, clock),
                new ShopService(shopRepo),
                new ReminderService(customerRepo, entryRepo, shopRepo, new JdbcReminderRepository(dataSource),
                        mailSender, clock),
                new UserService(userRepo, clock),
                new ProductService(new JdbcCategoryRepository(dataSource), productRepo),
                new SaleService(customerRepo, entryRepo, productRepo, new JdbcSaleRepository(dataSource),
                        new JdbcStockRepository(dataSource), clock),
                new PromiseService(customerRepo, entryRepo, new JdbcPromiseRepository(dataSource), clock),
                new AuditService(new JdbcAuditRepository(dataSource), userRepo, clock),
                version);
    }
}
