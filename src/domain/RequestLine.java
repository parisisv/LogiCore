package domain;

public final class RequestLine {
    private final Sku sku;
    private final int requestedCartons;

    public RequestLine(Sku sku, int requestedCartons) {
        if (sku == null) {
            throw new IllegalArgumentException("Every request line requires a SKU.");
        }
        if (requestedCartons <= 0) {
            throw new IllegalArgumentException("Enter a positive carton quantity for " + sku.getCode() + ".");
        }
        this.sku = sku;
        this.requestedCartons = requestedCartons;
    }

    public Sku getSku() {
        return sku;
    }

    public int getRequestedCartons() {
        return requestedCartons;
    }
}
