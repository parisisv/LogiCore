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
        // Registration is the only order operation in this increment, so commitment is
        // zero.
        return onHand(client, sku);
    }
}
