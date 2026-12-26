package domain;

import java.util.ArrayList;
import java.util.List;

public final class OperationalOrder {
    private final String id;
    private final ClientRequest request;
    private OrderStatus status;
    private final boolean onHold;
    private final List<OrderLine> lines;

    OperationalOrder(String id, ClientRequest request, boolean onHold) {
        this.id = id;
        this.request = request;
        this.status = OrderStatus.REGISTERED;
        this.onHold = onHold;

        List<OrderLine> operationalLines = new ArrayList<>();
        for (RequestLine requestLine : request.getLines()) {
            operationalLines.add(new OrderLine(requestLine));
        }
        this.lines = List.copyOf(operationalLines);
    }

    public String getId() {
        return id;
    }

    public ClientRequest getRequest() {
        return request;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public List<OrderLine> getLines() {
        return lines;
    }

    void checkCanStartPreparation() {
        if (status != OrderStatus.REGISTERED) {
            throw new IllegalArgumentException("Only a registered order can start preparation.");
        }
        if (onHold) {
            throw new IllegalArgumentException("Resolve the order hold before starting preparation.");
        }
    }

    void startPreparation() {
        checkCanStartPreparation();
        status = OrderStatus.IN_PREPARATION;
    }
}
