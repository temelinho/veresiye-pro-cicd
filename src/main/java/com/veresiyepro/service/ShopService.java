package com.veresiyepro.service;

import com.veresiyepro.model.ShopProfile;
import com.veresiyepro.repository.ShopProfileRepository;
import com.veresiyepro.util.Emails;
import com.veresiyepro.util.PhoneNumbers;

import java.util.Optional;

/** Dükkân bilgilerinin kuralları (FR-17). */
public class ShopService {

    static final int MAX_NAME_LENGTH = 100;

    private final ShopProfileRepository profiles;

    public ShopService(ShopProfileRepository profiles) {
        this.profiles = profiles;
    }

    /** Bilgiler henüz girilmemişse boş döner. */
    public Optional<ShopProfile> profile() {
        return profiles.find();
    }

    /** FR-17: dükkân ve sahip adı zorunlu, telefon ve e-posta isteğe bağlıdır. */
    public ShopProfile update(String shopName, String ownerName, String phone, String email) {
        ShopProfile profile = new ShopProfile(
                requireName(shopName, "shopName", "Dükkân adı"),
                requireName(ownerName, "ownerName", "Dükkân sahibinin adı"),
                PhoneNumbers.normalize(phone),
                Emails.normalize(email));
        profiles.save(profile);
        return profile;
    }

    private static String requireName(String raw, String field, String label) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException(field, label + " boş olamaz");
        }
        String name = raw.trim().replaceAll("\\s+", " ");
        if (name.length() > MAX_NAME_LENGTH) {
            throw new ValidationException(field, label + " en fazla " + MAX_NAME_LENGTH + " karakter olabilir");
        }
        if (name.codePoints().anyMatch(Character::isISOControl)) {
            throw new ValidationException(field, label + " geçersiz karakter içeriyor");
        }
        return name;
    }
}
