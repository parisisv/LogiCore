package data;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Shared R1 lookups. The calling service owns the connection and transaction. */
public final class ReferenceQueries {
    public record Partner(BigInteger id, String name) { }

    public record DeliveryAddress(BigInteger id, String label, String text) { }

    public record CatalogueItem(BigInteger skuId, String code, String description, String variant,
            String pack, Long unitsPerCarton, boolean active, BigInteger zoneId, String zoneCode,
            String zoneName, BigDecimal standardRateEur, BigDecimal premiumRateEur,
            long onHand, long committed, long available) { }

    public record Vehicle(BigInteger id, String code, String type, long positions, BigDecimal payloadKg) { }

    public List<ClientSummary> clients(Connection connection) throws SQLException {
        String sql = "SELECT client_id, client_name, pricing_tier FROM client ORDER BY client_name, client_id";
        List<ClientSummary> clients = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                clients.add(ClientRepository.readSummary(rows));
            }
        }
        return clients;
    }

    public List<Partner> suppliers(Connection connection, BigInteger clientId) throws SQLException {
        String sql = "SELECT s.supplier_id, s.supplier_name FROM client_supplier cs "
                + "JOIN supplier s ON s.supplier_id = cs.supplier_id "
                + "WHERE cs.client_id = ? ORDER BY s.supplier_name, s.supplier_id";
        return partners(connection, clientId, sql);
    }

    public List<Partner> recipients(Connection connection, BigInteger clientId) throws SQLException {
        String sql = "SELECT r.recipient_id, r.recipient_name FROM client_recipient cr "
                + "JOIN recipient r ON r.recipient_id = cr.recipient_id "
                + "WHERE cr.client_id = ? ORDER BY r.recipient_name, r.recipient_id";
        return partners(connection, clientId, sql);
    }

    private List<Partner> partners(Connection connection, BigInteger clientId, String sql) throws SQLException {
        List<Partner> partners = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBigDecimal(1, new BigDecimal(clientId));
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    partners.add(new Partner(rows.getBigDecimal(1).toBigIntegerExact(), rows.getString(2)));
                }
            }
        }
        return partners;
    }

    public List<DeliveryAddress> addresses(Connection connection, BigInteger clientId, BigInteger recipientId)
            throws SQLException {
        String sql = "SELECT a.address_id, a.address_label, a.address_text FROM recipient_address a "
                + "JOIN client_recipient cr ON cr.recipient_id = a.recipient_id "
                + "WHERE cr.client_id = ? AND cr.recipient_id = ? ORDER BY a.address_label, a.address_id";
        List<DeliveryAddress> addresses = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBigDecimal(1, new BigDecimal(clientId));
            statement.setBigDecimal(2, new BigDecimal(recipientId));
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    addresses.add(new DeliveryAddress(rows.getBigDecimal("address_id").toBigIntegerExact(),
                            rows.getString("address_label"), rows.getString("address_text")));
                }
            }
        }
        return addresses;
    }

    /** Balances come from the owner/SKU view even before the first receipt or inventory key. */
    public List<CatalogueItem> catalogue(Connection connection, BigInteger clientId) throws SQLException {
        String sql = "SELECT s.sku_id, s.sku_code, s.product_description, s.variant, s.pack_description, "
                + "s.units_per_carton, s.is_active, z.zone_id, z.zone_code, z.zone_name, "
                + "r.standard_rate_eur, r.premium_rate_eur, b.on_hand_cartons, b.committed_cartons, "
                + "b.available_cartons FROM v_inventory_balance b "
                + "JOIN sku s ON s.sku_id = b.sku_id JOIN warehouse_zone z ON z.zone_id = s.zone_id "
                + "JOIN v_sku_rate r ON r.sku_id = s.sku_id WHERE b.client_id = ? ORDER BY s.sku_code";
        List<CatalogueItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBigDecimal(1, new BigDecimal(clientId));
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    items.add(new CatalogueItem(rows.getBigDecimal("sku_id").toBigIntegerExact(),
                            rows.getString("sku_code"), rows.getString("product_description"),
                            rows.getString("variant"), rows.getString("pack_description"),
                            rows.getObject("units_per_carton", Long.class), rows.getBoolean("is_active"),
                            rows.getBigDecimal("zone_id").toBigIntegerExact(), rows.getString("zone_code"),
                            rows.getString("zone_name"), rows.getBigDecimal("standard_rate_eur"),
                            rows.getBigDecimal("premium_rate_eur"), rows.getLong("on_hand_cartons"),
                            rows.getLong("committed_cartons"), rows.getLong("available_cartons")));
                }
            }
        }
        return items;
    }

    public List<Vehicle> vehicles(Connection connection) throws SQLException {
        String sql = "SELECT vehicle_id, vehicle_code, vehicle_type, carton_position_limit, payload_limit_kg "
                + "FROM vehicle ORDER BY vehicle_code";
        List<Vehicle> vehicles = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                vehicles.add(new Vehicle(rows.getBigDecimal("vehicle_id").toBigIntegerExact(),
                        rows.getString("vehicle_code"), rows.getString("vehicle_type"),
                        rows.getLong("carton_position_limit"), rows.getBigDecimal("payload_limit_kg")));
            }
        }
        return vehicles;
    }

    /** R2/R3 call this before inserting the first line, in ascending owner/SKU order. */
    public void ensureInventoryKey(Connection connection, BigInteger clientId, BigInteger skuId)
            throws SQLException {
        if (connection.getAutoCommit()) {
            throw new SQLException("Inventory keys require the caller's transaction.");
        }
        String sql = "INSERT INTO inventory_key (client_id, sku_id) VALUES (?, ?) "
                + "ON DUPLICATE KEY UPDATE sku_id = sku_id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBigDecimal(1, new BigDecimal(clientId));
            statement.setBigDecimal(2, new BigDecimal(skuId));
            statement.executeUpdate();
        }
    }

    public boolean hasInventoryKey(Connection connection, BigInteger clientId, BigInteger skuId)
            throws SQLException {
        String sql = "SELECT 1 FROM inventory_key WHERE client_id = ? AND sku_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBigDecimal(1, new BigDecimal(clientId));
            statement.setBigDecimal(2, new BigDecimal(skuId));
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }
}
