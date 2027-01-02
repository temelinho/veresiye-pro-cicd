package com.veresiyepro.repository.jdbc;

import com.veresiyepro.db.DataAccessException;
import com.veresiyepro.model.AuditRecord;
import com.veresiyepro.model.LoginRecord;
import com.veresiyepro.model.Permission;
import com.veresiyepro.repository.AuditRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class JdbcAuditRepository implements AuditRepository {

    private final DataSource dataSource;

    public JdbcAuditRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void save(AuditRecord a) {
        String sql = "INSERT INTO audit_log (username, action, request, detail, created_at) VALUES (?, ?, ?, ?, ?)";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, a.username());
            ps.setString(2, a.action().name());
            ps.setString(3, a.request());
            ps.setString(4, a.detail());
            ps.setTimestamp(5, Timestamp.valueOf(a.createdAt()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("İşlem kaydı yazılamadı", e);
        }
    }

    @Override
    public void save(LoginRecord l) {
        String sql = "INSERT INTO login_log (username, api, success, created_at) VALUES (?, ?, ?, ?)";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, l.username());
            ps.setBoolean(2, l.api());
            ps.setBoolean(3, l.success());
            ps.setTimestamp(4, Timestamp.valueOf(l.createdAt()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Giriş kaydı yazılamadı", e);
        }
    }

    @Override
    public List<AuditRecord> findLatestActions(int limit) {
        String sql = "SELECT id, username, action, request, detail, created_at FROM audit_log ORDER BY id DESC LIMIT ?";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<AuditRecord> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(new AuditRecord(rs.getLong("id"), rs.getString("username"),
                            Permission.valueOf(rs.getString("action")), rs.getString("request"),
                            rs.getString("detail"), rs.getTimestamp("created_at").toLocalDateTime()));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new DataAccessException("İşlem kayıtları okunamadı", e);
        }
    }

    @Override
    public List<LoginRecord> findLatestLogins(int limit) {
        String sql = "SELECT id, username, api, success, created_at FROM login_log ORDER BY id DESC LIMIT ?";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<LoginRecord> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(new LoginRecord(rs.getLong("id"), rs.getString("username"), rs.getBoolean("api"),
                            rs.getBoolean("success"), rs.getTimestamp("created_at").toLocalDateTime()));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Giriş kayıtları okunamadı", e);
        }
    }
}
