package com.veresiyepro.repository;

import com.veresiyepro.model.Customer;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository {

    Customer save(Customer customer);

    /** Ad, telefon, e-posta ve limiti günceller; kayıt yoksa false döner. */
    boolean update(Customer customer);

    Optional<Customer> findById(long id);

    Optional<Customer> findByPhone(String phone);

    List<Customer> findAll();

    boolean deleteById(long id);
}
