package domain;

public final class OrderLine {
    private final RequestLine requestLine;
    private final int cartons;

    OrderLine(RequestLine requestLine) {
        this.requestLine = requestLine;
        this.cartons = requestLine.getRequestedCartons();
    }

    public RequestLine getRequestLine() {
        return requestLine;
    }

    public Sku getSku() {
        return requestLine.getSku();
    }

    public int getCartons() {
        return cartons;
    }
}
