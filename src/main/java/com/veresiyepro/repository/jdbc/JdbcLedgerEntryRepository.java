package com.veresiyepro.repository.jdbc;

import com.veresiyepro.db.DataAccessException;
import com.veresiyepro.model.EntryType;
import com.veresiyepro.model.LedgerEntry;
import com.veresiyepro.repository.LedgerEntryRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class JdbcLedgerEntryRepository implements LedgerEntryRepository {

    private static final String SIGNED_SUM =
            "COALESCE(SUM(CASE WHEN entry_type = 'DEBT' THEN amount ELSE -amount END), 0)";

    private final DataSource dataSource;

    public JdbcLedgerEntryRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public LedgerEntry save(LedgerEntry e) {
        String sql = "INSERT INTO ledger_entry (customer_id, entry_type, amount, description, created_at) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, e.customerId());
            ps.setString(2, e.type().name());
            ps.setBigDecimal(3, e.amount());
            ps.setString(4, e.description());
            ps.setTimestamp(5, Timestamp.valueOf(e.createdAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return e.withId(keys.getLong(1));
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Hareket kaydedilemedi", ex);
        }
    }

    @Override
    public List<LedgerEntry> findByCustomerId(long customerId) {
        String sql = "SELECT id, customer_id, entry_type, amount, description, created_at FROM ledger_entry "
                + "WHERE customer_id = ? ORDER BY created_at DESC, id DESC";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                List<LedgerEntry> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(new LedgerEntry(
                            rs.getLong("id"),
                            rs.getLong("customer_id"),
                            EntryType.valueOf(rs.getString("entry_type")),
                            rs.getBigDecimal("amount"),
                            rs.getString("description"),
                            rs.getTimestamp("created_at").toLocalDateTime()));
                }
                return result;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Hareketler okunamadı", ex);
        }
    }

    @Override
    public BigDecimal balanceOf(long customerId) {
        String sql = "SELECT " + SIGNED_SUM + " FROM ledger_entry WHERE customer_id = ?";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1).setScale(2);
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Bakiye hesaplanamadı", ex);
        }
    }

    @Override
    public Map<Long, BigDecimal> allBalances() {
        String sql = "SELECT customer_id, " + SIGNED_SUM + " FROM ledger_entry GROUP BY customer_id";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            Map<Long, BigDecimal> result = new HashMap<>();
            while (rs.next()) {
                result.put(rs.getLong(1), rs.getBigDecimal(2).setScale(2));
            }
            return result;
        } catch (SQLException ex) {
            throw new DataAccessException("Bakiyeler hesaplanamadı", ex);
        }
    }

    @Override
    public int deleteByCustomerId(long customerId) {
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM ledger_entry WHERE customer_id = ?")) {
            ps.setLong(1, customerId);
            return ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Hareketler silinemedi", ex);
        }
    }
}
