package com.veresiyepro.repository.jdbc;

import com.veresiyepro.db.DataAccessException;
import com.veresiyepro.model.PaymentPromise;
import com.veresiyepro.model.PromiseStatus;
import com.veresiyepro.repository.PromiseRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcPromiseRepository implements PromiseRepository {

    private static final String SELECT = "SELECT p.id, p.customer_id, c.full_name, p.due_date, p.amount, p.status, "
            + "p.created_at FROM payment_promise p JOIN customer c ON c.id = p.customer_id ";

    private final DataSource dataSource;

    public JdbcPromiseRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public long save(PaymentPromise p) {
        String sql = "INSERT INTO payment_promise (customer_id, due_date, amount, status, created_at) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, p.customerId());
            ps.setDate(2, Date.valueOf(p.dueDate()));
            ps.setBigDecimal(3, p.amount());
            ps.setString(4, p.status().name());
            ps.setTimestamp(5, Timestamp.valueOf(p.createdAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ödeme sözü kaydedilemedi", e);
        }
    }

    @Override
    public boolean close(long id, PromiseStatus status) {
        String sql = "UPDATE payment_promise SET status = ? WHERE id = ? AND status = 'OPEN'";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, id);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Ödeme sözü güncellenemedi", e);
        }
    }

    @Override
    public Optional<PaymentPromise> findById(long id, LocalDate today) {
        return query(SELECT + "WHERE p.id = ?", id, today).stream().findFirst();
    }

    @Override
    public List<PaymentPromise> findOpen(LocalDate today) {
        return query(SELECT + "WHERE p.status = 'OPEN' ORDER BY p.due_date, p.id", null, today);
    }

    @Override
    public List<PaymentPromise> findByCustomerId(long customerId, LocalDate today) {
        return query(SELECT + "WHERE p.customer_id = ? ORDER BY p.id DESC", customerId, today);
    }

    private List<PaymentPromise> query(String sql, Long parameter, LocalDate today) {
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (parameter != null) {
                ps.setLong(1, parameter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<PaymentPromise> result = new ArrayList<>();
                while (rs.next()) {
                    LocalDate dueDate = rs.getDate("due_date").toLocalDate();
                    PromiseStatus status = PromiseStatus.valueOf(rs.getString("status"));
                    result.add(new PaymentPromise(rs.getLong("id"), rs.getLong("customer_id"),
                            rs.getString("full_name"), dueDate, rs.getBigDecimal("amount"), status,
                            rs.getTimestamp("created_at").toLocalDateTime(),
                            status == PromiseStatus.OPEN && dueDate.isBefore(today)));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ödeme sözleri okunamadı", e);
        }
    }
}
