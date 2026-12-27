package com.veresiyepro.repository.jdbc;

import com.veresiyepro.db.DataAccessException;
import com.veresiyepro.model.Customer;
import com.veresiyepro.repository.CustomerRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcCustomerRepository implements CustomerRepository {

    private static final String COLUMNS = "id, full_name, phone, email, credit_limit, created_at";

    private final DataSource dataSource;

    public JdbcCustomerRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Customer save(Customer c) {
        String sql = "INSERT INTO customer (full_name, phone, email, credit_limit, created_at) VALUES (?, ?, ?, ?, ?)";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, c.fullName());
            ps.setString(2, c.phone());
            ps.setString(3, c.email());
            ps.setBigDecimal(4, c.creditLimit());
            ps.setTimestamp(5, Timestamp.valueOf(c.createdAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return c.withId(keys.getLong(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Müşteri kaydedilemedi", e);
        }
    }

    @Override
    public boolean update(Customer c) {
        String sql = "UPDATE customer SET full_name = ?, phone = ?, email = ?, credit_limit = ? WHERE id = ?";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, c.fullName());
            ps.setString(2, c.phone());
            ps.setString(3, c.email());
            ps.setBigDecimal(4, c.creditLimit());
            ps.setLong(5, c.id());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Müşteri güncellenemedi", e);
        }
    }

    @Override
    public Optional<Customer> findById(long id) {
        return queryOne("SELECT " + COLUMNS + " FROM customer WHERE id = ?", ps -> ps.setLong(1, id));
    }

    @Override
    public Optional<Customer> findByPhone(String phone) {
        return queryOne("SELECT " + COLUMNS + " FROM customer WHERE phone = ?", ps -> ps.setString(1, phone));
    }

    @Override
    public List<Customer> findAll() {
        String sql = "SELECT " + COLUMNS + " FROM customer ORDER BY full_name, id";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Customer> result = new ArrayList<>();
            while (rs.next()) {
                result.add(map(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Müşteriler okunamadı", e);
        }
    }

    @Override
    public boolean deleteById(long id) {
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM customer WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Müşteri silinemedi", e);
        }
    }

    private Optional<Customer> queryOne(String sql, ParamSetter setter) {
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            setter.set(ps);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Müşteri okunamadı", e);
        }
    }

    private static Customer map(ResultSet rs) throws SQLException {
        return new Customer(
                rs.getLong("id"),
                rs.getString("full_name"),
                rs.getString("phone"),
                rs.getString("email"),
                rs.getBigDecimal("credit_limit"),
                rs.getTimestamp("created_at").toLocalDateTime());
    }

    @FunctionalInterface
    interface ParamSetter {
        void set(PreparedStatement ps) throws SQLException;
    }
}
