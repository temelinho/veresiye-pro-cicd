package com.veresiyepro.repository;

import com.veresiyepro.model.Role;
import com.veresiyepro.model.User;

import java.util.List;
import java.util.Optional;

public interface UserRepository {

    User save(User user);

    /** Ad, parola, rol ve etkinliği değiştirir; kullanıcı adı değişmez. */
    boolean update(User user);

    Optional<User> findById(long id);

    Optional<User> findByUsername(String username);

    /** Kullanıcı adına göre sıralı. */
    List<User> findAll();

    /** En yetkili rol önce. */
    List<Role> findRoles();
}
