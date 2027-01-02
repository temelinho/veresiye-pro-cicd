package com.veresiyepro.repository;

import com.veresiyepro.model.Product;

import java.util.List;
import java.util.Optional;

public interface ProductRepository {

    Product save(Product product);

    boolean update(Product product);

    Optional<Product> findById(long id);

    List<Product> findAll();
}
