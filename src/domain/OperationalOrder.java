package domain;

import java.util.ArrayList;
import java.util.List;

public final class OperationalOrder {
    private final String id;
    private final ClientRequest request;
    private final OrderStatus status;
    private final List<OrderLine> lines;

    OperationalOrder(String id, ClientRequest request) {
        this.id = id;
        this.request = request;
        this.status = OrderStatus.REGISTERED;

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
}
