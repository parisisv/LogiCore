package domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class ClientRequest {
    private final Client client;
    private final String clientReference;
    private final Recipient recipient;
    private final String savedDeliveryAddress;
    private final LocalDate orderDate;
    private final LocalDateTime registeredAt;
    private final List<RequestLine> lines;

    ClientRequest(Client client, String clientReference, Recipient recipient, Address address,
            LocalDate orderDate, LocalDateTime registeredAt, List<RequestLine> lines) {
        this.client = client;
        this.clientReference = clientReference;
        this.recipient = recipient;
        this.savedDeliveryAddress = address.getAddressText();
        this.orderDate = orderDate;
        this.registeredAt = registeredAt;
        this.lines = List.copyOf(lines);
    }

    public Client getClient() {
        return client;
    }

    public String getClientReference() {
        return clientReference;
    }

    public Recipient getRecipient() {
        return recipient;
    }

    public String getSavedDeliveryAddress() {
        return savedDeliveryAddress;
    }

    public LocalDate getOrderDate() {
        return orderDate;
    }

    public LocalDateTime getRegisteredAt() {
        return registeredAt;
    }

    public List<RequestLine> getLines() {
        return lines;
    }
}
