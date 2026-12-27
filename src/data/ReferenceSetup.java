package data;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Inserts for the disposable R1 data set, all on the authorized setup transaction. */
public final class ReferenceSetup {
    private final Connection connection;
    private final BigInteger actorId;
    private final AuditService audit = new AuditService();

    public ReferenceSetup(Connection connection, BigInteger actorId) {
        this.connection = connection;
        this.actorId = actorId;
    }

    public BigInteger createClient(String name) throws SQLException {
        requireUnused("SELECT client_id FROM client WHERE client_name = ?", name);
        BigInteger id = new ClientRepository().insertDemoClient(connection, name);
        audit.record(connection, actorId, "CREATE_DEMO_CLIENT", "Client", id,
                "Created " + name + " with the default STANDARD tier.", null);
        return id;
    }

    public BigInteger createSupplier(String name) throws SQLException {
        requireUnused("SELECT supplier_id FROM supplier WHERE supplier_name = ?", name);
        BigInteger id = insert("INSERT INTO supplier (supplier_name) VALUES (?)", name);
        audit.record(connection, actorId, "CREATE_SUPPLIER", "Supplier", id, "Created " + name, null);
        return id;
    }

    public BigInteger createRecipient(String name) throws SQLException {
        requireUnused("SELECT recipient_id FROM recipient WHERE recipient_name = ?", name);
        BigInteger id = insert("INSERT INTO recipient (recipient_name) VALUES (?)", name);
        audit.record(connection, actorId, "CREATE_RECIPIENT", "Recipient", id, "Created " + name, null);
        return id;
    }

    public void addAddress(BigInteger recipientId, String label, String text) throws SQLException {
        String sql = "INSERT INTO recipient_address (recipient_id, address_label, address_text) VALUES (?, ?, ?)";
        BigInteger id = insert(sql, recipientId, label, text);
        audit.record(connection, actorId, "CREATE_ADDRESS", "RecipientAddress", id,
                "Added " + label + " for recipient " + recipientId + " at " + text, null);
    }

    public void linkSupplier(BigInteger clientId, BigInteger supplierId) throws SQLException {
        link("INSERT INTO client_supplier (client_id, supplier_id) VALUES (?, ?)", clientId, supplierId);
        audit.record(connection, actorId, "LINK_SUPPLIER", "Client", clientId,
                "Linked supplier " + supplierId, null);
    }

    public void linkRecipient(BigInteger clientId, BigInteger recipientId) throws SQLException {
        link("INSERT INTO client_recipient (client_id, recipient_id) VALUES (?, ?)", clientId, recipientId);
        audit.record(connection, actorId, "LINK_RECIPIENT", "Client", clientId,
                "Linked recipient " + recipientId, null);
    }

    private void link(String sql, BigInteger clientId, BigInteger partnerId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBigDecimal(1, new BigDecimal(clientId));
            statement.setBigDecimal(2, new BigDecimal(partnerId));
            statement.executeUpdate();
        }
    }

    public BigInteger createZone(String code, String name) throws SQLException {
        requireUnused("SELECT zone_id FROM warehouse_zone WHERE zone_code = ?", code);
        BigInteger id = insert("INSERT INTO warehouse_zone (zone_code, zone_name) VALUES (?, ?)", code, name);
        audit.record(connection, actorId, "CREATE_ZONE", "WarehouseZone", id,
                "Created " + code + " " + name, null);
        return id;
    }

    public BigInteger createSku(String code, String description, String variant, String pack,
            int units, BigInteger zoneId, BigDecimal rate) throws SQLException {
        requireUnused("SELECT sku_id FROM sku WHERE sku_code = ?", code);
        String sql = "INSERT INTO sku (sku_code, product_description, variant, pack_description, "
                + "units_per_carton, zone_id, standard_rate_eur) VALUES (?, ?, ?, ?, ?, ?, ?)";
        BigInteger id = insert(sql, code, description, variant, pack, units, zoneId, rate);
        audit.record(connection, actorId, "CREATE_SKU", "Sku", id,
                "Created " + code + " " + description + " " + variant + ", " + pack
                        + ", zone " + zoneId + ", STANDARD EUR " + rate, null);
        return id;
    }

    public BigInteger createVehicle(String code, String type, int positions, BigDecimal payloadKg)
            throws SQLException {
        requireUnused("SELECT vehicle_id FROM vehicle WHERE vehicle_code = ?", code);
        String sql = "INSERT INTO vehicle (vehicle_code, vehicle_type, carton_position_limit, payload_limit_kg) "
                + "VALUES (?, ?, ?, ?)";
        BigInteger id = insert(sql, code, type, positions, payloadKg);
        audit.record(connection, actorId, "CREATE_VEHICLE", "Vehicle", id,
                "Created " + code + " " + type + ", " + positions + " positions, " + payloadKg + " kg", null);
        return id;
    }

    // Names need not be unique in the schema. Never attach demo links to a pre-existing namesake.
    private void requireUnused(String sql, String value) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, value);
            try (ResultSet rows = statement.executeQuery()) {
                if (rows.next()) {
                    throw new IllegalArgumentException("Demo name or code already in use: " + value
                            + ". No setup changes saved.");
                }
            }
        }
    }

    private BigInteger insert(String sql, Object... values) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Reference insert did not return an ID.");
                }
                return keys.getBigDecimal(1).toBigIntegerExact();
            }
        }
    }
}
