package domain;

import java.util.List;

public final class Recipient {
    private final String id;
    private final String name;
    private final List<Address> addresses;

    public Recipient(String id, String name, List<Address> addresses) {
        this.id = id;
        this.name = name;
        this.addresses = List.copyOf(addresses);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    Address findAddress(String addressId) {
        for (Address address : addresses) {
            if (address.getId().equals(addressId)) {
                return address;
            }
        }
        throw new IllegalArgumentException("The selected address does not belong to this recipient.");
    }
}
