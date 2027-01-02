package com.veresiyepro.repository.jdbc;

import com.veresiyepro.db.DataAccessException;
import com.veresiyepro.model.Category;
import com.veresiyepro.repository.CategoryRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcCategoryRepository implements CategoryRepository {

    private final DataSource dataSource;

    public JdbcCategoryRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Category save(String name) {
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement("INSERT INTO category (name) VALUES (?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return new Category(keys.getLong(1), name);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Kategori kaydedilemedi", e);
        }
    }

    @Override
    public Optional<Category> findById(long id) {
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT id, name FROM category WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Kategori okunamadı", e);
        }
    }

    @Override
    public List<Category> findAll() {
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT id, name FROM category ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            List<Category> result = new ArrayList<>();
            while (rs.next()) {
                result.add(map(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Kategoriler okunamadı", e);
        }
    }

    @Override
    public boolean deleteById(long id) {
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM category WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Kategori silinemedi", e);
        }
    }

    private static Category map(ResultSet rs) throws SQLException {
        return new Category(rs.getLong("id"), rs.getString("name"));
    }
}
