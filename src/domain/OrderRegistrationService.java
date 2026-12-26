package domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class OrderRegistrationService {
    private final Inventory inventory;
    private final AuditLog auditLog;
    private final List<OperationalOrder> orders = new ArrayList<>();

    public OrderRegistrationService(Inventory inventory, AuditLog auditLog) {
        this.inventory = inventory;
        this.auditLog = auditLog;
    }

    public RegistrationResult register(Employee actor, Client client, String clientReference,
            Recipient selectedRecipient, Address selectedAddress,
            LocalDate orderDate, List<RequestLine> requestLines) {
        if (actor == null || !actor.canRegisterOrders()) {
            throw new IllegalArgumentException("An active Office employee must register the order.");
        }
        if (client == null || selectedRecipient == null || selectedAddress == null || orderDate == null) {
            throw new IllegalArgumentException("Select a client, recipient, delivery address and order date.");
        }
        if (clientReference == null || clientReference.isBlank()) {
            throw new IllegalArgumentException("Enter a client reference.");
        }
        if (requestLines == null || requestLines.isEmpty()) {
            throw new IllegalArgumentException("Enter at least one SKU line.");
        }

        String reference = clientReference.strip();
        checkUniqueReference(client, reference);
        Recipient recipient = client.findAuthorizedRecipient(selectedRecipient.getId());
        Address address = recipient.findAddress(selectedAddress.getId());
        Map<String, Integer> availableBySku = validateLinesAndReadStock(client, requestLines);

        LocalDateTime registeredAt = LocalDateTime.now();
        ClientRequest request = new ClientRequest(
                client, reference, recipient, address, orderDate, registeredAt, requestLines);
        String orderId = String.format(Locale.ROOT, "O-%04d", orders.size() + 1);
        OperationalOrder order = new OperationalOrder(orderId, request, false);
        RegistrationResult result = new RegistrationResult(order, availableBySku);

        AuditEntry requestEntry = new AuditEntry(
                registeredAt, actor.getId(), "REGISTER_CLIENT_REQUEST", "ClientRequest",
                client.getId() + "/" + reference, "Created original request for order " + orderId);
        AuditEntry orderEntry = new AuditEntry(
                registeredAt, actor.getId(), "REGISTER_OPERATIONAL_ORDER", "OperationalOrder",
                orderId, "Created in REGISTERED status with zero cartons committed.");

        // Each registered order holds its original request. A single list stores the
        // pair for this increment, which has exactly one operational order per request.
        orders.add(order);
        auditLog.record(requestEntry);
        auditLog.record(orderEntry);
        return result;
    }

    private void checkUniqueReference(Client client, String reference) {
        for (OperationalOrder order : orders) {
            ClientRequest existing = order.getRequest();
            if (existing.getClient().getId().equals(client.getId())
                    && existing.getClientReference().equals(reference)) {
                throw new IllegalArgumentException(
                        "Client reference " + reference + " already exists for " + client.getId()
                                + " on order " + order.getId() + ".");
            }
        }
    }

    private Map<String, Integer> validateLinesAndReadStock(Client client, List<RequestLine> lines) {
        Map<String, Integer> availableBySku = new HashMap<>();

        for (RequestLine line : lines) {
            if (line == null) {
                throw new IllegalArgumentException("Every request line requires a SKU and quantity.");
            }

            Sku sku = line.getSku();
            if (availableBySku.containsKey(sku.getCode())) {
                throw new IllegalArgumentException("Enter " + sku.getCode() + " only once per request.");
            }
            if (!sku.isActive()) {
                throw new IllegalArgumentException("SKU " + sku.getCode() + " is inactive.");
            }
            if (!sku.hasValidStandardRate()) {
                throw new IllegalArgumentException("SKU " + sku.getCode() + " requires a valid STANDARD rate.");
            }

            availableBySku.put(sku.getCode(), available(client, sku));
        }
        return availableBySku;
    }

    public int getRequestCount() {
        return orders.size();
    }

    public int getOrderCount() {
        return orders.size();
    }

    public int available(Client client, Sku sku) {
        return inventory.available(client, sku, orders);
    }

    public int committed(Client client, Sku sku) {
        return inventory.committed(client, sku, orders);
    }

    public OperationalOrder findOrderById(Employee actor, String orderId) {
        if (actor == null || !actor.canViewOrders()) {
            throw new IllegalArgumentException("An active Office, Warehouse or Manager employee must view orders.");
        }
        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException("Enter an order ID.");
        }

        for (OperationalOrder order : orders) {
            if (order.getId().equals(orderId.strip())) {
                return order;
            }
        }
        return null;
    }

    public List<OperationalOrder> getWarehouseWorklist(Employee actor) {
        if (actor == null || !actor.canViewWarehouseWorklist()) {
            throw new IllegalArgumentException("An active Warehouse or Manager employee must view preparation work.");
        }

        List<OperationalOrder> worklist = new ArrayList<>();
        for (OperationalOrder order : orders) {
            if (order.getStatus() == OrderStatus.REGISTERED
                    || order.getStatus() == OrderStatus.IN_PREPARATION) {
                worklist.add(order);
            }
        }
        return List.copyOf(worklist);
    }

    public static final class RegistrationResult {
        private final OperationalOrder order;
        private final Map<String, Integer> availableBySku;

        private RegistrationResult(OperationalOrder order, Map<String, Integer> availableBySku) {
            this.order = order;
            this.availableBySku = Map.copyOf(availableBySku);
        }

        public OperationalOrder getOrder() {
            return order;
        }

        public int getAvailableCartons(String skuCode) {
            Integer available = availableBySku.get(skuCode);
            if (available == null) {
                throw new IllegalArgumentException("SKU " + skuCode + " is not on this request.");
            }
            return available;
        }
    }
}
