package data;

import domain.ClientTier;

import java.math.BigInteger;

public final class ClientSummary {
    private final BigInteger id;
    private final String name;
    private final ClientTier tier;

    ClientSummary(BigInteger id, String name, ClientTier tier) {
        if (id == null || id.signum() <= 0 || name == null || name.isBlank() || tier == null) {
            throw new IllegalArgumentException("A client summary requires an ID, name and pricing tier.");
        }
        this.id = id;
        this.name = name;
        this.tier = tier;
    }

    public BigInteger getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public ClientTier getTier() {
        return tier;
    }
}
