package com.veresiyepro.repository.jdbc;

import com.veresiyepro.db.DataAccessException;
import com.veresiyepro.model.LedgerEntry;
import com.veresiyepro.model.Sale;
import com.veresiyepro.model.SaleItem;
import com.veresiyepro.repository.SaleRepository;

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

public class JdbcSaleRepository implements SaleRepository {

    private static final String SELECT = "SELECT s.id, s.customer_id, s.entry_id, s.created_at, u.username, "
            + "e.cancelled_at FROM sale s JOIN ledger_entry e ON e.id = s.entry_id "
            + "JOIN app_user u ON u.id = s.user_id ";

    private final DataSource dataSource;

    public JdbcSaleRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Sale save(Sale sale, LedgerEntry debt) {
        try (Connection con = dataSource.getConnection()) {
            con.setAutoCommit(false);
            try {
                long entryId = JdbcLedgerEntryRepository.insert(con, debt);
                long saleId = insertSale(con, sale, entryId);
                insertItems(con, sale, saleId);
                con.commit();
                return sale.withIds(saleId, entryId);
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);   // bağlantı havuza geri döner
            }
        } catch (SQLException e) {
            throw new DataAccessException("Satış kaydedilemedi", e);
        }
    }

    @Override
    public Optional<Sale> findById(long id) {
        return query(SELECT + "WHERE s.id = ?", id).stream().findFirst();
    }

    @Override
    public List<Sale> findByCustomerId(long customerId) {
        return query(SELECT + "WHERE s.customer_id = ? ORDER BY s.created_at DESC, s.id DESC", customerId);
    }

    private static long insertSale(Connection con, Sale sale, long entryId) throws SQLException {
        String sql = "INSERT INTO sale (customer_id, entry_id, user_id, created_at) "
                + "VALUES (?, ?, (SELECT id FROM app_user WHERE username = ?), ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, sale.customerId());
            ps.setLong(2, entryId);
            ps.setString(3, sale.soldBy());
            ps.setTimestamp(4, Timestamp.valueOf(sale.createdAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    private static void insertItems(Connection con, Sale sale, long saleId) throws SQLException {
        String itemSql = "INSERT INTO sale_item (sale_id, product_id, quantity, unit_price) VALUES (?, ?, ?, ?)";
        String stockSql = "INSERT INTO stock_movement (product_id, sale_id, movement_type, quantity, created_at) "
                + "VALUES (?, ?, 'SALE', ?, ?)";
        try (PreparedStatement item = con.prepareStatement(itemSql);
             PreparedStatement stock = con.prepareStatement(stockSql)) {
            for (SaleItem i : sale.items()) {
                item.setLong(1, saleId);
                item.setLong(2, i.productId());
                item.setInt(3, i.quantity());
                item.setBigDecimal(4, i.unitPrice());
                item.executeUpdate();

                stock.setLong(1, i.productId());
                stock.setLong(2, saleId);
                stock.setInt(3, -i.quantity());
                stock.setTimestamp(4, Timestamp.valueOf(sale.createdAt()));
                stock.executeUpdate();
            }
        }
    }

    private List<Sale> query(String sql, long parameter) {
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, parameter);
            try (ResultSet rs = ps.executeQuery()) {
                List<Sale> result = new ArrayList<>();
                while (rs.next()) {
                    long id = rs.getLong("id");
                    result.add(new Sale(id, rs.getLong("customer_id"), rs.getLong("entry_id"),
                            rs.getString("username"), rs.getTimestamp("created_at").toLocalDateTime(),
                            rs.getTimestamp("cancelled_at") != null, items(con, id)));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Satışlar okunamadı", e);
        }
    }

    private static List<SaleItem> items(Connection con, long saleId) throws SQLException {
        String sql = "SELECT i.product_id, p.name, i.quantity, i.unit_price FROM sale_item i "
                + "JOIN product p ON p.id = i.product_id WHERE i.sale_id = ? ORDER BY i.id";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, saleId);
            try (ResultSet rs = ps.executeQuery()) {
                List<SaleItem> items = new ArrayList<>();
                while (rs.next()) {
                    items.add(new SaleItem(rs.getLong("product_id"), rs.getString("name"), rs.getInt("quantity"),
                            rs.getBigDecimal("unit_price")));
                }
                return items;
            }
        }
    }
}
