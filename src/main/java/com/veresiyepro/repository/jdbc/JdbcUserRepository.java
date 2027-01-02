package com.veresiyepro.repository.jdbc;

import com.veresiyepro.db.DataAccessException;
import com.veresiyepro.model.Permission;
import com.veresiyepro.model.Role;
import com.veresiyepro.model.User;
import com.veresiyepro.repository.UserRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class JdbcUserRepository implements UserRepository {

    private static final String SELECT =
            "SELECT id, username, password_hash, full_name, role_code, active, created_at FROM app_user ";

    private final DataSource dataSource;

    public JdbcUserRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public User save(User u) {
        String sql = "INSERT INTO app_user (username, password_hash, full_name, role_code, active, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.username());
            ps.setString(2, u.passwordHash());
            ps.setString(3, u.fullName());
            ps.setString(4, u.role().code());
            ps.setBoolean(5, u.active());
            ps.setTimestamp(6, Timestamp.valueOf(u.createdAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return u.withId(keys.getLong(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Kullanıcı kaydedilemedi", e);
        }
    }

    @Override
    public boolean update(User u) {
        String sql = "UPDATE app_user SET password_hash = ?, full_name = ?, role_code = ?, active = ? WHERE id = ?";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, u.passwordHash());
            ps.setString(2, u.fullName());
            ps.setString(3, u.role().code());
            ps.setBoolean(4, u.active());
            ps.setLong(5, u.id());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Kullanıcı güncellenemedi", e);
        }
    }

    @Override
    public Optional<User> findById(long id) {
        return query(SELECT + "WHERE id = ?", id).stream().findFirst();
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return query(SELECT + "WHERE username = ?", username).stream().findFirst();
    }

    @Override
    public List<User> findAll() {
        return query(SELECT + "ORDER BY username", null);
    }

    @Override
    public List<Role> findRoles() {
        try (Connection con = dataSource.getConnection()) {
            return List.copyOf(roles(con).values());
        } catch (SQLException e) {
            throw new DataAccessException("Roller okunamadı", e);
        }
    }

    private List<User> query(String sql, Object parameter) {
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (parameter != null) {
                ps.setObject(1, parameter);
            }
            Map<String, Role> roles = roles(con);
            List<User> users = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(new User(rs.getLong("id"), rs.getString("username"), rs.getString("password_hash"),
                            rs.getString("full_name"), roles.get(rs.getString("role_code")), rs.getBoolean("active"),
                            rs.getTimestamp("created_at").toLocalDateTime()));
                }
            }
            return users;
        } catch (SQLException e) {
            throw new DataAccessException("Kullanıcılar okunamadı", e);
        }
    }

    private static Map<String, Role> roles(Connection con) throws SQLException {
        String sql = "SELECT r.code, r.name, p.permission FROM role r "
                + "LEFT JOIN role_permission p ON p.role_code = r.code ORDER BY r.sort_order";
        Map<String, Role> roles = new LinkedHashMap<>();
        try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String code = rs.getString("code");
                Role role = roles.get(code);
                if (role == null) {
                    Set<Permission> permissions = EnumSet.noneOf(Permission.class);
                    role = new Role(code, rs.getString("name"), permissions);
                    roles.put(code, role);
                }
                String permission = rs.getString("permission");
                if (permission != null) {
                    role.permissions().add(Permission.valueOf(permission));
                }
            }
        }
        return roles;
    }
}
