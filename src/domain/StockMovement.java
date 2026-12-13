package domain;

import java.time.LocalDateTime;

public final class StockMovement {
    private final Client client;
    private final Sku sku;
    private final int cartons;
    private final String receiptReference;
    private final LocalDateTime occurredAt;
    private final Employee recordedBy;

    // Increment 1 uses only inbound movements from previously confirmed receipts.
    public StockMovement(Client client, Sku sku, int cartons, String receiptReference,
            LocalDateTime occurredAt, Employee recordedBy) {
        if (cartons <= 0) {
            throw new IllegalArgumentException("An inbound movement requires a positive quantity.");
        }
        if (receiptReference == null || receiptReference.isBlank()) {
            throw new IllegalArgumentException("An inbound movement requires a confirmed receipt reference.");
        }

        this.client = client;
        this.sku = sku;
        this.cartons = cartons;
        this.receiptReference = receiptReference;
        this.occurredAt = occurredAt;
        this.recordedBy = recordedBy;
    }

    public Client getClient() {
        return client;
    }

    public Sku getSku() {
        return sku;
    }

    public int getCartons() {
        return cartons;
    }

    public String getReceiptReference() {
        return receiptReference;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public Employee getRecordedBy() {
        return recordedBy;
    }
}
