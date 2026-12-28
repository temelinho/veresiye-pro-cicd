package com.veresiyepro.repository.jdbc;

import com.veresiyepro.db.DataAccessException;
import com.veresiyepro.model.Reminder;
import com.veresiyepro.model.ReminderTemplate;
import com.veresiyepro.repository.ReminderRepository;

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

public class JdbcReminderRepository implements ReminderRepository {

    private final DataSource dataSource;

    public JdbcReminderRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Optional<ReminderTemplate> findTemplate() {
        String sql = "SELECT subject, body FROM reminder_template WHERE id = 1";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next()
                    ? Optional.of(new ReminderTemplate(rs.getString("subject"), rs.getString("body")))
                    : Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Hatırlatma şablonu okunamadı", e);
        }
    }

    @Override
    public void saveTemplate(ReminderTemplate t) {
        String sql = "MERGE INTO reminder_template (id, subject, body) KEY (id) VALUES (1, ?, ?)";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, t.subject());
            ps.setString(2, t.body());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Hatırlatma şablonu kaydedilemedi", e);
        }
    }

    @Override
    public Reminder save(Reminder r) {
        String sql = "INSERT INTO reminder (customer_id, email, subject, body, sent_at, simulated) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, r.customerId());
            ps.setString(2, r.email());
            ps.setString(3, r.subject());
            ps.setString(4, r.body());
            ps.setTimestamp(5, Timestamp.valueOf(r.sentAt()));
            ps.setBoolean(6, r.simulated());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return r.withId(keys.getLong(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Hatırlatma kaydedilemedi", e);
        }
    }

    @Override
    public List<Reminder> findByCustomerId(long customerId) {
        String sql = "SELECT id, customer_id, email, subject, body, sent_at, simulated FROM reminder "
                + "WHERE customer_id = ? ORDER BY sent_at DESC, id DESC";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, customerId);
            List<Reminder> result = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new Reminder(rs.getLong("id"), rs.getLong("customer_id"), rs.getString("email"),
                            rs.getString("subject"), rs.getString("body"),
                            rs.getTimestamp("sent_at").toLocalDateTime(), rs.getBoolean("simulated")));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Hatırlatmalar okunamadı", e);
        }
    }
}
