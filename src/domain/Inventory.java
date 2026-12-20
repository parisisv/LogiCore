package domain;

import java.util.List;

public final class Inventory {
    private final List<StockMovement> inboundMovements;

    public Inventory(List<StockMovement> confirmedReceiptMovements) {
        this.inboundMovements = List.copyOf(confirmedReceiptMovements);
    }

    public int onHand(Client client, Sku sku) {
        int cartons = 0;
        for (StockMovement movement : inboundMovements) {
            if (movement.getClient().getId().equals(client.getId())
                    && movement.getSku().getCode().equals(sku.getCode())) {
                cartons += movement.getCartons();
            }
        }
        return cartons;
    }

    public int available(Client client, Sku sku) {
        // I1/F1 keep commitments outside this in-memory rehearsal.
        // F4 will derive and lock committed cartons from active work.
        return onHand(client, sku);
    }
}
