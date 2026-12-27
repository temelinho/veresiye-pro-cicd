package com.veresiyepro.repository;

import com.veresiyepro.model.ShopProfile;

import java.util.Optional;

/** Uygulamada tek dükkân vardır; kayıt ya yoktur ya da bir tanedir. */
public interface ShopProfileRepository {

    Optional<ShopProfile> find();

    /** Kayıt yoksa ekler, varsa değiştirir. */
    void save(ShopProfile profile);
}
