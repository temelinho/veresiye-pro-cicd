package com.veresiyepro.repository.jdbc;

import com.veresiyepro.db.DataAccessException;
import com.veresiyepro.model.MovementType;
import com.veresiyepro.model.StockMovement;
import com.veresiyepro.repository.StockRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class JdbcStockRepository implements StockRepository {

    private final DataSource dataSource;

    public JdbcStockRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void save(StockMovement m) {
        String sql = "INSERT INTO stock_movement (product_id, movement_type, quantity, created_at) VALUES (?, ?, ?, ?)";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, m.productId());
            ps.setString(2, m.type().name());
            ps.setInt(3, m.quantity());
            ps.setTimestamp(4, Timestamp.valueOf(m.createdAt()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Stok hareketi kaydedilemedi", e);
        }
    }

    @Override
    public List<StockMovement> findByProductId(long productId) {
        String sql = "SELECT id, product_id, movement_type, quantity, created_at FROM stock_movement "
                + "WHERE product_id = ? ORDER BY created_at DESC, id DESC";
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                List<StockMovement> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(new StockMovement(rs.getLong("id"), rs.getLong("product_id"),
                            MovementType.valueOf(rs.getString("movement_type")), rs.getInt("quantity"),
                            rs.getTimestamp("created_at").toLocalDateTime()));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Stok hareketleri okunamadı", e);
        }
    }
}
