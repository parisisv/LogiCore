package domain;

import java.util.ArrayList;
import java.util.List;

public final class AuditLog {
    private final List<AuditEntry> entries = new ArrayList<>();

    void record(AuditEntry entry) {
        entries.add(entry);
    }

    public List<AuditEntry> getEntries() {
        return List.copyOf(entries);
    }
}
