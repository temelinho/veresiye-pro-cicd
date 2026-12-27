package com.veresiyepro.repository.jdbc;

import com.veresiyepro.db.DataAccessException;
import com.veresiyepro.model.ShopProfile;
import com.veresiyepro.repository.ShopProfileRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class JdbcShopProfileRepository implements ShopProfileRepository {

    private final DataSource dataSource;

    public JdbcShopProfileRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<ShopProfile> find() {
        String sql = "SELECT shop_name, owner_name, phone, email FROM shop_profile WHERE id = 1";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return Optional.empty();
            }
            return Optional.of(new ShopProfile(rs.getString("shop_name"), rs.getString("owner_name"),
                    rs.getString("phone"), rs.getString("email")));
        } catch (SQLException e) {
            throw new DataAccessException("Dükkân bilgileri okunamadı", e);
        }
    }

    @Override
    public void save(ShopProfile p) {
        String sql = "MERGE INTO shop_profile (id, shop_name, owner_name, phone, email) KEY (id) VALUES (1, ?, ?, ?, ?)";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, p.shopName());
            ps.setString(2, p.ownerName());
            ps.setString(3, p.phone());
            ps.setString(4, p.email());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Dükkân bilgileri kaydedilemedi", e);
        }
    }
}
