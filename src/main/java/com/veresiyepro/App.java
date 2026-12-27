package com.veresiyepro;

import com.veresiyepro.repository.CustomerRepository;
import com.veresiyepro.repository.LedgerEntryRepository;
import com.veresiyepro.repository.jdbc.JdbcCustomerRepository;
import com.veresiyepro.repository.jdbc.JdbcLedgerEntryRepository;
import com.veresiyepro.repository.jdbc.JdbcShopProfileRepository;
import com.veresiyepro.service.CustomerService;
import com.veresiyepro.service.LedgerService;
import com.veresiyepro.service.ShopService;

import javax.sql.DataSource;
import java.time.Clock;

/** Uygulamanın bileşenlerini birbirine bağlayan basit "composition root". */
public record App(DataSource dataSource, CustomerService customers, LedgerService ledger, ShopService shop,
                  String version) {

    public static App create(DataSource dataSource, Clock clock, String version) {
        CustomerRepository customerRepo = new JdbcCustomerRepository(dataSource);
        LedgerEntryRepository entryRepo = new JdbcLedgerEntryRepository(dataSource);
        return new App(dataSource,
                new CustomerService(customerRepo, entryRepo, clock),
                new LedgerService(customerRepo, entryRepo, clock),
                new ShopService(new JdbcShopProfileRepository(dataSource)),
                version);
    }
}
