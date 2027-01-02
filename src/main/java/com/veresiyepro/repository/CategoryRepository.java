package com.veresiyepro.repository;

import com.veresiyepro.model.Category;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository {

    Category save(String name);

    Optional<Category> findById(long id);

    List<Category> findAll();

    boolean deleteById(long id);
}
