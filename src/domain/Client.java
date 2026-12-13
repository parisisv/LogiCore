package domain;

import java.util.List;

public final class Client {
    private final String id;
    private final String name;
    private final ClientTier tier;
    private final List<Recipient> authorizedRecipients;

    public Client(String id, String name, ClientTier tier, List<Recipient> authorizedRecipients) {
        this.id = id;
        this.name = name;
        this.tier = tier;
        this.authorizedRecipients = List.copyOf(authorizedRecipients);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public ClientTier getTier() {
        return tier;
    }

    Recipient findAuthorizedRecipient(String recipientId) {
        for (Recipient recipient : authorizedRecipients) {
            if (recipient.getId().equals(recipientId)) {
                return recipient;
            }
        }
        throw new IllegalArgumentException("The selected recipient is not linked to this client.");
    }
}
