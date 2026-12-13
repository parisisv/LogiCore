package domain;

public final class Address {
    private final String id;
    private final String addressText;

    public Address(String id, String addressText) {
        if (id == null || id.isBlank() || addressText == null || addressText.isBlank()) {
            throw new IllegalArgumentException("An address requires an ID and address text.");
        }
        this.id = id;
        this.addressText = addressText;
    }

    public String getId() {
        return id;
    }

    public String getAddressText() {
        return addressText;
    }
}
