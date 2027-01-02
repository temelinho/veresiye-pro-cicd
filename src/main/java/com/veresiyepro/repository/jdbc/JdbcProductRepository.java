package com.veresiyepro.repository.jdbc;

import com.veresiyepro.db.DataAccessException;
import com.veresiyepro.model.Category;
import com.veresiyepro.model.Product;
import com.veresiyepro.repository.ProductRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcProductRepository implements ProductRepository {

    private static final String SELECT = "SELECT p.id, p.name, p.price, p.active, c.id AS category_id, "
            + "c.name AS category_name, (SELECT COALESCE(SUM(m.quantity), 0) FROM stock_movement m "
            + "WHERE m.product_id = p.id) AS stock FROM product p JOIN category c ON c.id = p.category_id ";

    private final DataSource dataSource;

    public JdbcProductRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Product save(Product p) {
        String sql = "INSERT INTO product (name, category_id, price, active) VALUES (?, ?, ?, ?)";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            setFields(ps, p);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return p.withId(keys.getLong(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ürün kaydedilemedi", e);
        }
    }

    @Override
    public boolean update(Product p) {
        String sql = "UPDATE product SET name = ?, category_id = ?, price = ?, active = ? WHERE id = ?";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            setFields(ps, p);
            ps.setLong(5, p.id());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Ürün güncellenemedi", e);
        }
    }

    @Override
    public Optional<Product> findById(long id) {
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT + "WHERE p.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ürün okunamadı", e);
        }
    }

    @Override
    public List<Product> findAll() {
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT + "ORDER BY p.id");
             ResultSet rs = ps.executeQuery()) {
            List<Product> result = new ArrayList<>();
            while (rs.next()) {
                result.add(map(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Ürünler okunamadı", e);
        }
    }

    private static void setFields(PreparedStatement ps, Product p) throws SQLException {
        ps.setString(1, p.name());
        ps.setLong(2, p.category().id());
        ps.setBigDecimal(3, p.price());
        ps.setBoolean(4, p.active());
    }

    private static Product map(ResultSet rs) throws SQLException {
        return new Product(rs.getLong("id"), rs.getString("name"),
                new Category(rs.getLong("category_id"), rs.getString("category_name")),
                rs.getBigDecimal("price"), rs.getLong("stock"), rs.getBoolean("active"));
    }
}
