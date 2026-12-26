package domain;

import java.time.LocalDateTime;
import java.util.StringJoiner;

public final class PreparationService {
    private final OrderRegistrationService registration;
    private final AuditLog auditLog;

    public PreparationService(OrderRegistrationService registration, AuditLog auditLog) {
        this.registration = registration;
        this.auditLog = auditLog;
    }

    public OperationalOrder start(Employee actor, String orderId) {
        if (actor == null || !actor.canStartPreparation()) {
            throw new IllegalArgumentException("An active Warehouse employee must start preparation.");
        }
        OperationalOrder order = registration.findOrderById(actor, orderId);
        if (order == null) {
            throw new IllegalArgumentException("No order found for " + orderId.strip() + ".");
        }

        order.checkCanStartPreparation();
        checkAllLines(order);
        order.startPreparation();
        auditLog.record(new AuditEntry(
                LocalDateTime.now(), actor.getId(), "START_PREPARATION", "OperationalOrder",
                order.getId(), "Changed REGISTERED to IN_PREPARATION and committed all order lines."));
        return order;
    }

    private void checkAllLines(OperationalOrder order) {
        Client client = order.getRequest().getClient();
        StringJoiner shortages = new StringJoiner(", ");
        for (OrderLine line : order.getLines()) {
            Sku sku = line.getSku();
            int shortage = line.getCartons() - registration.available(client, sku);
            if (shortage > 0) {
                shortages.add(sku.getCode() + " short by " + shortage);
            }
        }
        if (shortages.length() > 0) {
            throw new IllegalArgumentException("Insufficient stock for " + order.getId()
                    + " (" + shortages + "). No cartons were committed.");
        }
    }
}
