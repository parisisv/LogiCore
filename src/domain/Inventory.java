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

    int committed(Client client, Sku sku, List<OperationalOrder> orders) {
        int cartons = 0;
        for (OperationalOrder order : orders) {
            if (order.getStatus() == OrderStatus.IN_PREPARATION
                    && order.getRequest().getClient().getId().equals(client.getId())) {
                for (OrderLine line : order.getLines()) {
                    if (line.getSku().getCode().equals(sku.getCode())) {
                        cartons += line.getCartons();
                    }
                }
            }
        }
        return cartons;
    }

    int available(Client client, Sku sku, List<OperationalOrder> orders) {
        return onHand(client, sku) - committed(client, sku, orders);
    }
}
