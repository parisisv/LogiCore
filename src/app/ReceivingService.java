package app;

import data.AuditService;
import data.ClientSummary;
import data.ReceivingRepository;
import data.ReceivingRepository.Delivery;
import data.ReceivingRepository.Item;
import data.ReferenceQueries;
import domain.EmployeeRole;
import domain.ReceivingLines;
import domain.ReceivingLines.Line;

import java.math.BigInteger;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class ReceivingService {
    public record Detail(Delivery delivery, List<Item> items) { }
    public record ExpectationChoices(List<ReferenceQueries.Partner> suppliers,
            List<ReferenceQueries.CatalogueItem> catalogue) { }

    private final AuthService auth;
    private final ReferenceQueries references = new ReferenceQueries();
    private final ReceivingRepository repository = new ReceivingRepository();
    private final AuditService audit = new AuditService();

    public ReceivingService(AuthService auth) {
        this.auth = auth;
    }

    public List<ClientSummary> clients(AuthService.Session session) throws SQLException {
        return F5SetupService.inTransaction(Connection.TRANSACTION_READ_COMMITTED, connection -> {
            auth.requirePermission(connection, session, EmployeeRole.OFFICE);
            return references.clients(connection);
        });
    }

    public ExpectationChoices expectationChoices(AuthService.Session session, BigInteger clientId)
            throws SQLException {
        return F5SetupService.inTransaction(Connection.TRANSACTION_READ_COMMITTED, connection -> {
            auth.requirePermission(connection, session, EmployeeRole.OFFICE);
            requireId(clientId, "client");
            return new ExpectationChoices(references.suppliers(connection, clientId),
                    references.catalogue(connection, clientId));
        });
    }

    public BigInteger expect(AuthService.Session session, BigInteger clientId, BigInteger supplierId,
            String authorization, List<Line> lines) throws SQLException {
        return F5SetupService.inTransaction(Connection.TRANSACTION_READ_COMMITTED, connection -> {
            auth.requirePermission(connection, session, EmployeeRole.OFFICE);
            requireId(clientId, "client");
            requireId(supplierId, "supplier");
            String note = requiredText(authorization, "Client authorization", 500);
            ReceivingLines expected = new ReceivingLines(lines);
            boolean linked = references.suppliers(connection, clientId).stream()
                    .anyMatch(partner -> partner.id().equals(supplierId));
            if (!linked) {
                throw new IllegalArgumentException("Select a supplier linked to this client.");
            }
            repository.requireKnownSkus(connection, expected.inSkuOrder());
            BigInteger deliveryId = repository.insertExpectation(connection, clientId, supplierId, note,
                    session.employeeId());
            for (Line line : expected.inSkuOrder()) {
                references.ensureInventoryKey(connection, clientId, line.skuId());
                repository.insertExpectedLine(connection, deliveryId, clientId, line);
            }
            audit.record(connection, session.employeeId(), "REGISTER_EXPECTATION", "ExpectedDelivery",
                    deliveryId, "Registered " + expected.inSkuOrder().size() + " expected SKU lines for client " + clientId
                            + " from supplier " + supplierId + ".", null);
            return deliveryId;
        });
    }

    public Detail confirmReceipt(AuthService.Session session, BigInteger deliveryId, String supplierReference,
            List<Line> lines) throws SQLException {
        return F5SetupService.inTransaction(Connection.TRANSACTION_READ_COMMITTED, connection -> {
            auth.requirePermission(connection, session, EmployeeRole.WAREHOUSE);
            requireId(deliveryId, "delivery");
            repository.lockDelivery(connection, deliveryId);
            Delivery delivery = repository.delivery(connection, deliveryId);
            if (delivery.receiptReference() != null) {
                throw new IllegalArgumentException("Delivery " + deliveryId + " already received under "
                        + delivery.receiptReference() + ".");
            }
            String reference = requiredText(supplierReference, "Supplier delivery reference", 100);
            ReceivingLines accepted = new ReceivingLines(lines);
            List<Line> expected = new ArrayList<>();
            for (Item item : repository.items(connection, deliveryId)) {
                expected.add(new Line(item.skuId(), item.expected()));
            }
            new ReceivingLines(expected).requireExactReceipt(accepted);
            for (Line line : accepted.inSkuOrder()) {
                repository.lockInventoryKey(connection, delivery.clientId(), line.skuId());
            }
            repository.insertReceipt(connection, delivery, reference, session.employeeId());
            for (Line line : accepted.inSkuOrder()) {
                repository.insertReceiptLine(connection, deliveryId, line);
            }
            audit.record(connection, session.employeeId(), "CONFIRM_RECEIPT", "InboundReceipt", deliveryId,
                    "Received all " + expected.size() + " SKU lines for client " + delivery.clientId()
                            + " from supplier " + delivery.supplierId() + " under " + reference + ".", null);
            return detail(connection, deliveryId);
        });
    }

    public List<Delivery> pending(AuthService.Session session) throws SQLException {
        return F5SetupService.inTransaction(Connection.TRANSACTION_READ_COMMITTED, connection -> {
            auth.requirePermission(connection, session, EmployeeRole.WAREHOUSE);
            return repository.pending(connection);
        });
    }

    public Detail detail(AuthService.Session session, BigInteger deliveryId) throws SQLException {
        return F5SetupService.inTransaction(Connection.TRANSACTION_REPEATABLE_READ, connection -> {
            auth.requirePermission(connection, session, EmployeeRole.WAREHOUSE);
            requireId(deliveryId, "delivery");
            return detail(connection, deliveryId);
        });
    }

    private Detail detail(Connection connection, BigInteger deliveryId) throws SQLException {
        return new Detail(repository.delivery(connection, deliveryId),
                List.copyOf(repository.items(connection, deliveryId)));
    }

    private static void requireId(BigInteger id, String label) {
        if (id == null || id.signum() <= 0 || id.bitLength() > 64) {
            throw new IllegalArgumentException("Select a valid " + label + " ID.");
        }
    }

    private static String requiredText(String value, String field, int limit) {
        String text = value == null ? "" : value.strip();
        if (text.isEmpty() || text.codePointCount(0, text.length()) > limit) {
            throw new IllegalArgumentException(field + " must contain 1 to " + limit + " characters.");
        }
        return text;
    }
}
