package data;

import domain.ReceivingLines.Line;

import java.math.BigInteger;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Receiving statements participate in the calling service's transaction. */
public final class ReceivingRepository {
    public record Delivery(BigInteger id, BigInteger clientId, String clientName, BigInteger supplierId,
            String supplierName, String authorization, String receiptReference) { }

    public record Item(BigInteger skuId, String code, String zoneCode, long expected, Long accepted) { }

    private static final String DELIVERY_SELECT = """
            SELECT d.delivery_id, d.client_id, c.client_name, d.supplier_id, s.supplier_name,
                   d.authorization_note, r.supplier_delivery_ref
            FROM expected_delivery d
            JOIN client c ON c.client_id = d.client_id
            JOIN supplier s ON s.supplier_id = d.supplier_id
            LEFT JOIN inbound_receipt r ON r.delivery_id = d.delivery_id
            """;

    private static void requireTransaction(Connection connection) throws SQLException {
        if (connection.getAutoCommit()) {
            throw new SQLException("Receiving locks and writes require the caller's transaction.");
        }
    }

    public void requireKnownSkus(Connection connection, List<Line> lines) throws SQLException {
        requireTransaction(connection);
        // Keep each selected SKU available until its inventory key and expectation line are saved.
        String sql = "SELECT sku_id FROM sku WHERE sku_id = ? FOR SHARE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Line line : lines) {
                statement.setObject(1, line.skuId());
                try (ResultSet rows = statement.executeQuery()) {
                    if (!rows.next()) {
                        throw new IllegalArgumentException("Unknown SKU ID " + line.skuId() + ".");
                    }
                }
            }
        }
    }

    public BigInteger insertExpectation(Connection connection, BigInteger owner, BigInteger supplier,
            String note, BigInteger actor) throws SQLException {
        requireTransaction(connection);
        String sql = """
                INSERT INTO expected_delivery
                    (client_id, supplier_id, authorization_note, registered_at, registered_by)
                VALUES (?, ?, ?, UTC_TIMESTAMP(6), ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setObject(1, owner);
            statement.setObject(2, supplier);
            statement.setString(3, note);
            statement.setObject(4, actor);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Expected delivery insert returned no ID.");
                }
                return keys.getBigDecimal(1).toBigIntegerExact();
            }
        }
    }

    public void insertExpectedLine(Connection connection, BigInteger delivery, BigInteger owner, Line line)
            throws SQLException {
        requireTransaction(connection);
        String sql = "INSERT INTO expected_delivery_line (delivery_id, client_id, sku_id, expected_cartons) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, delivery);
            statement.setObject(2, owner);
            statement.setObject(3, line.skuId());
            statement.setLong(4, line.cartons());
            statement.executeUpdate();
        }
    }

    public List<Delivery> pending(Connection connection) throws SQLException {
        String sql = DELIVERY_SELECT + "WHERE r.delivery_id IS NULL ORDER BY d.delivery_id";
        List<Delivery> deliveries = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                deliveries.add(readDelivery(rows));
            }
        }
        return deliveries;
    }

    public Delivery delivery(Connection connection, BigInteger id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(DELIVERY_SELECT + "WHERE d.delivery_id = ?")) {
            statement.setObject(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new IllegalArgumentException("Expected delivery " + id + " does not exist.");
                }
                return readDelivery(rows);
            }
        }
    }

    private Delivery readDelivery(ResultSet row) throws SQLException {
        return new Delivery(row.getBigDecimal("delivery_id").toBigIntegerExact(),
                row.getBigDecimal("client_id").toBigIntegerExact(), row.getString("client_name"),
                row.getBigDecimal("supplier_id").toBigIntegerExact(), row.getString("supplier_name"),
                row.getString("authorization_note"), row.getString("supplier_delivery_ref"));
    }

    public List<Item> items(Connection connection, BigInteger id) throws SQLException {
        String sql = """
                SELECT l.sku_id, s.sku_code, z.zone_code, l.expected_cartons, r.accepted_cartons
                FROM expected_delivery_line l
                JOIN sku s ON s.sku_id = l.sku_id
                JOIN warehouse_zone z ON z.zone_id = s.zone_id
                LEFT JOIN receipt_line r ON r.delivery_id = l.delivery_id AND r.sku_id = l.sku_id
                WHERE l.delivery_id = ? ORDER BY l.sku_id
                """;
        List<Item> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    items.add(new Item(rows.getBigDecimal("sku_id").toBigIntegerExact(), rows.getString("sku_code"),
                            rows.getString("zone_code"), rows.getLong("expected_cartons"),
                            rows.getObject("accepted_cartons", Long.class)));
                }
            }
        }
        return items;
    }

    public void lockDelivery(Connection connection, BigInteger id) throws SQLException {
        requireTransaction(connection);
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT delivery_id FROM expected_delivery WHERE delivery_id = ? FOR UPDATE")) {
            statement.setObject(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new IllegalArgumentException("Expected delivery " + id + " does not exist.");
                }
            }
        }
    }

    public void lockInventoryKey(Connection connection, BigInteger owner, BigInteger skuId) throws SQLException {
        requireTransaction(connection);
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT sku_id FROM inventory_key WHERE client_id = ? AND sku_id = ? FOR UPDATE")) {
            statement.setObject(1, owner);
            statement.setObject(2, skuId);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    throw new SQLException("Missing inventory key for expected SKU " + skuId + ".");
                }
            }
        }
    }

    public void insertReceipt(Connection connection, Delivery delivery, String reference, BigInteger actor)
            throws SQLException {
        requireTransaction(connection);
        String sql = """
                INSERT INTO inbound_receipt
                    (delivery_id, supplier_id, supplier_delivery_ref, received_at, received_by)
                VALUES (?, ?, ?, UTC_TIMESTAMP(6), ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, delivery.id());
            statement.setObject(2, delivery.supplierId());
            statement.setString(3, reference);
            statement.setObject(4, actor);
            statement.executeUpdate();
        } catch (SQLException failure) {
            // The expectation is locked and still pending. The other unique key is the supplier's reference.
            if (failure.getErrorCode() == 1062) {
                throw new IllegalArgumentException("Supplier delivery reference already used for this supplier.", failure);
            }
            throw failure;
        }
    }

    public void insertReceiptLine(Connection connection, BigInteger delivery, Line line) throws SQLException {
        requireTransaction(connection);
        String sql = "INSERT INTO receipt_line (delivery_id, sku_id, accepted_cartons) VALUES (?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, delivery);
            statement.setObject(2, line.skuId());
            statement.setLong(3, line.cartons());
            statement.executeUpdate();
        }
    }
}
