package app;

import data.ClientRepository;
import data.ClientSummary;
import data.ConnectionFactory;
import data.ReferenceQueries;
import data.ReferenceQueries.CatalogueItem;
import data.ReferenceQueries.DeliveryAddress;
import data.ReferenceQueries.Partner;
import data.ReferenceQueries.Vehicle;
import data.ReferenceSetup;
import domain.EmployeeRole;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

final class R1DemoService {
    private final AuthService auth;
    private final ReferenceQueries queries = new ReferenceQueries();

    R1DemoService(AuthService auth) {
        this.auth = auth;
    }

    record Owners(BigInteger alphaId, BigInteger betaId) { }

    record CatalogueIds(BigInteger zoneId, BigInteger skuId, BigInteger vehicleId) { }

    record Destination(Partner recipient, List<DeliveryAddress> addresses) { }

    record References(ClientSummary client, List<Partner> suppliers, List<Destination> destinations,
            List<CatalogueItem> catalogue, List<Vehicle> vehicles) { }

    Owners seedPartners(AuthService.Session session) throws SQLException {
        // Serialize the demo name checks and inserts because partner names have no unique index.
        return F5SetupService.inTransaction(Connection.TRANSACTION_SERIALIZABLE, connection -> {
            auth.requirePermission(connection, session, EmployeeRole.OFFICE);
            ReferenceSetup setup = new ReferenceSetup(connection, session.employeeId());
            BigInteger alpha = setup.createClient("Alpha");
            BigInteger beta = setup.createClient("Beta");
            BigInteger first = setup.createSupplier("North Supply");
            BigInteger second = setup.createSupplier("South Supply");
            setup.linkSupplier(alpha, first);
            setup.linkSupplier(beta, second);

            BigInteger shared = setup.createRecipient("Central Retail");
            setup.linkRecipient(alpha, shared);
            setup.linkRecipient(beta, shared);
            setup.addAddress(shared, "East branch", "10 East Street");
            setup.addAddress(shared, "West branch", "20 West Street");

            BigInteger north = setup.createRecipient("North Distribution");
            setup.linkRecipient(alpha, north);
            setup.addAddress(north, "North dock", "30 North Street");
            return new Owners(alpha, beta);
        });
    }

    CatalogueIds seedCatalogue(AuthService.Session session) throws SQLException {
        return F5SetupService.inTransaction(Connection.TRANSACTION_READ_COMMITTED, connection -> {
            auth.requirePermission(connection, session, EmployeeRole.MANAGER);
            ReferenceSetup setup = new ReferenceSetup(connection, session.employeeId());
            BigInteger zone = setup.createZone("Z01", "Electronics");
            BigInteger sku = setup.createSku("KB-01", "Keyboard", "Black", "10 keyboards per carton",
                    10, zone, new BigDecimal("5.55"));
            BigInteger vehicle = setup.createVehicle("T01", "TRUCK", 20, new BigDecimal("1000.000"));
            return new CatalogueIds(zone, sku, vehicle);
        });
    }

    List<ClientSummary> clients(AuthService.Session session) throws SQLException {
        return F5SetupService.inTransaction(Connection.TRANSACTION_READ_COMMITTED, connection -> {
            auth.requirePermission(connection, session, EmployeeRole.OFFICE);
            return queries.clients(connection);
        });
    }

    References references(AuthService.Session session, BigInteger clientId) throws SQLException {
        return F5SetupService.inTransaction(Connection.TRANSACTION_READ_COMMITTED, connection -> {
            auth.requirePermission(connection, session, EmployeeRole.OFFICE);
            ClientSummary client = new ClientRepository().findById(connection, clientId);
            if (client == null) {
                throw new IllegalArgumentException("No client found for ID " + clientId + ".");
            }
            List<Destination> destinations = new ArrayList<>();
            for (Partner recipient : queries.recipients(connection, clientId)) {
                destinations.add(new Destination(recipient, queries.addresses(connection, clientId, recipient.id())));
            }
            return new References(client, queries.suppliers(connection, clientId), destinations,
                    queries.catalogue(connection, clientId), queries.vehicles(connection));
        });
    }

    /** Exercise the first-use and retry paths without posting an expectation or request. */
    void checkKey(AuthService.Session session, BigInteger clientId, BigInteger skuId) throws SQLException {
        try (Connection connection = ConnectionFactory.open()) {
            connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            connection.setAutoCommit(false);
            try {
                auth.requirePermission(connection, session, EmployeeRole.OFFICE);
                queries.ensureInventoryKey(connection, clientId, skuId);
                queries.ensureInventoryKey(connection, clientId, skuId);
                if (!queries.hasInventoryKey(connection, clientId, skuId)) {
                    throw new SQLException("Inventory key missing after retry.");
                }
            } finally {
                connection.rollback();
            }
        }
    }
}
